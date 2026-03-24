package com.cereal_management.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.cereal_management.dto.StorageLocationRequest;
import com.cereal_management.dto.StorageLocationTreeNode;
import com.cereal_management.dto.StorageLocationView;
import com.cereal_management.exception.BadRequestException;
import com.cereal_management.model.StorageLocation;
import com.cereal_management.model.StorageLocationType;
import com.cereal_management.model.StorageZone;
import com.cereal_management.dto.LocationInventoryView;
import com.cereal_management.repository.InventoryBatchRepository;
import com.cereal_management.repository.StorageLocationRepository;
import com.cereal_management.repository.StorageZoneRepository;
import com.cereal_management.repository.WarehouseRepository;

@Service
public class StorageLocationService {

    private static final int MAX_HIERARCHY_DEPTH = 50;

    private final StorageLocationRepository storageLocationRepository;
    private final StorageZoneRepository storageZoneRepository;
    private final WarehouseRepository warehouseRepository;
    private final InventoryBatchRepository inventoryBatchRepository;

    public StorageLocationService(
            StorageLocationRepository storageLocationRepository,
            StorageZoneRepository storageZoneRepository,
            WarehouseRepository warehouseRepository,
            InventoryBatchRepository inventoryBatchRepository
    ) {
        this.storageLocationRepository = storageLocationRepository;
        this.storageZoneRepository = storageZoneRepository;
        this.warehouseRepository = warehouseRepository;
        this.inventoryBatchRepository = inventoryBatchRepository;
    }

    public StorageLocationView create(StorageLocationRequest request) {
        StorageLocation location = new StorageLocation();
        applyRequest(location, request, null, true);
        StorageLocation saved = storageLocationRepository.save(location);
        return toView(saved, null);
    }

    public StorageLocationView update(Long id, StorageLocationRequest request) {
        StorageLocation location = storageLocationRepository.findById(id)
                .orElseThrow(() -> new BadRequestException("Không tìm thấy vị trí lưu trữ: " + id));
        applyRequest(location, request, id, false);
        StorageLocation saved = storageLocationRepository.save(location);
        return toView(saved, null);
    }

    public void delete(Long id) {
        if (storageLocationRepository.existsByParentId(id)) {
            throw new BadRequestException("Không thể xóa vị trí vì còn vị trí con.");
        }
        storageLocationRepository.deleteById(id);
    }

    public List<StorageLocationView> getLocations(Long warehouseId) {
        if (warehouseId == null) {
            throw new BadRequestException("Vui lòng chọn kho.");
        }
        List<StorageLocation> locations = storageLocationRepository.findByWarehouseIdOrderByLocationCodeAsc(warehouseId);
        Map<Long, StorageLocation> map = new HashMap<>();
        for (StorageLocation location : locations) {
            map.put(location.getLocationId(), location);
        }
        List<StorageLocationView> results = new ArrayList<>();
        for (StorageLocation location : locations) {
            StorageLocation parent = location.getParentId() != null ? map.get(location.getParentId()) : null;
            results.add(toView(location, parent));
        }
        return results;
    }

    public List<StorageLocationTreeNode> getLocationTree(Long warehouseId) {
        if (warehouseId == null) {
            throw new BadRequestException("Vui lòng chọn kho.");
        }
        List<StorageLocation> locations = storageLocationRepository.findByWarehouseId(warehouseId);
        Map<Long, StorageLocationTreeNode> nodeMap = new HashMap<>();
        for (StorageLocation location : locations) {
            StorageLocationTreeNode node = new StorageLocationTreeNode();
            node.setId(location.getLocationId());
            node.setCode(location.getLocationCode());
            node.setName(location.getLocationCode());
            node.setType(location.getType() != null ? location.getType().name() : null);
            node.setStatus(location.getStatus());
            node.setCapacity(location.getCapacity());
            nodeMap.put(location.getLocationId(), node);
        }

        List<StorageLocationTreeNode> roots = new ArrayList<>();
        for (StorageLocation location : locations) {
            StorageLocationTreeNode node = nodeMap.get(location.getLocationId());
            Long parentId = location.getParentId();
            StorageLocationTreeNode parentNode = parentId != null ? nodeMap.get(parentId) : null;
            if (parentNode == null) {
                roots.add(node);
            } else {
                parentNode.getChildren().add(node);
            }
        }

        Comparator<StorageLocationTreeNode> byCode = Comparator
                .comparing(StorageLocationTreeNode::getCode, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
        sortTree(roots, byCode);
        return roots;
    }

    public String getNextCode(Long warehouseId) {
        if (warehouseId == null) {
            throw new BadRequestException("Vui l??ng ch???n kho.");
        }
        if (!warehouseRepository.existsById(warehouseId)) {
            throw new BadRequestException("Kho kh??ng t???n t???i.");
        }
        return generateNextCode(warehouseId);
    }

    public List<LocationInventoryView> getInventoryByLocation(Long locationId) {
        if (locationId == null) {
            throw new BadRequestException("Vui lòng chọn vị trí.");
        }
        StorageLocation root = storageLocationRepository.findById(locationId)
                .orElseThrow(() -> new BadRequestException("Không tìm thấy vị trí lưu trữ."));
        List<StorageLocation> locations = storageLocationRepository.findByWarehouseId(root.getWarehouseId());
        Map<Long, List<Long>> childrenMap = new HashMap<>();
        for (StorageLocation location : locations) {
            if (location.getParentId() == null) {
                continue;
            }
            childrenMap.computeIfAbsent(location.getParentId(), key -> new ArrayList<>())
                    .add(location.getLocationId());
        }
        List<Long> locationIds = new ArrayList<>();
        Map<Long, Boolean> visited = new HashMap<>();
        List<Long> stack = new ArrayList<>();
        stack.add(locationId);
        while (!stack.isEmpty()) {
            Long current = stack.remove(stack.size() - 1);
            if (visited.putIfAbsent(current, Boolean.TRUE) != null) {
                continue;
            }
            locationIds.add(current);
            List<Long> children = childrenMap.get(current);
            if (children != null) {
                stack.addAll(children);
            }
        }
        if (locationIds.isEmpty()) {
            return List.of();
        }
        return inventoryBatchRepository.findInventoryByLocationIds(locationIds);
    }

    private void sortTree(List<StorageLocationTreeNode> nodes, Comparator<StorageLocationTreeNode> comparator) {
        nodes.sort(comparator);
        for (StorageLocationTreeNode node : nodes) {
            if (node.getChildren() != null && !node.getChildren().isEmpty()) {
                sortTree(node.getChildren(), comparator);
            }
        }
    }

    private void applyRequest(
            StorageLocation location,
            StorageLocationRequest request,
            Long currentId,
            boolean isCreate
    ) {
        if (request == null) {
            throw new BadRequestException("Dữ liệu yêu cầu không hợp lệ.");
        }

        String code = safeTrim(request.getCode());

        Long warehouseId = request.getWarehouseId();
        if (warehouseId == null) {
            if (isCreate) {
                throw new BadRequestException("Kho là bắt buộc.");
            }
            warehouseId = location.getWarehouseId();
        }
        if (warehouseId == null || !warehouseRepository.existsById(warehouseId)) {
            throw new BadRequestException("Kho không tồn tại.");
        }

        
        if (code == null) {
            if (isCreate) {
                code = generateNextCode(warehouseId);
            } else {
                code = location.getLocationCode();
            }
        }
        if (code == null) {
            throw new BadRequestException("M?? v??? tr?? l?? b???t bu???c.");
        }

        StorageLocationType type = resolveType(request.getType(), location.getType(), isCreate);
        Integer capacity = request.getCapacity();
        if (capacity != null && capacity < 0) {
            throw new BadRequestException("Sức chứa phải lớn hơn hoặc bằng 0.");
        }

        Long parentId = request.getParentId();
        if (!isCreate && parentId == null && type != StorageLocationType.ZONE) {
            parentId = location.getParentId();
        }
        StorageLocation parent = null;
        if (parentId != null) {
            if (currentId != null && currentId.equals(parentId)) {
                throw new BadRequestException("Không thể chọn chính nó làm cha.");
            }
            parent = storageLocationRepository.findById(parentId)
                    .orElseThrow(() -> new BadRequestException("Không tìm thấy vị trí cha."));
            if (parent.getWarehouseId() == null || !parent.getWarehouseId().equals(warehouseId)) {
                throw new BadRequestException("Vị trí cha phải thuộc cùng kho.");
            }
        }

        validateHierarchy(type, parentId, parent);
        ensureNoCircularHierarchy(currentId, parentId);

        StorageLocation existing = storageLocationRepository
                .findByLocationCode(code)
                .orElse(null);
        if (existing != null && (currentId == null || !existing.getLocationId().equals(currentId))) {
            throw new BadRequestException("Mã vị trí đã tồn tại.");
        }

        Long zoneId = resolveZoneId(request.getZoneId(), warehouseId, location.getZoneId(), isCreate);
        String status = safeTrim(request.getStatus());
        if (status == null) {
            status = isCreate ? "ACTIVE" : location.getStatus();
        }

        location.setLocationCode(code);
        location.setWarehouseId(warehouseId);
        location.setZoneId(zoneId);
        location.setType(type);
        location.setCapacity(capacity);
        location.setParentId(parentId);
        location.setStatus(status);
    }

    private StorageLocationType resolveType(String typeValue, StorageLocationType current, boolean isCreate) {
        if (typeValue == null || typeValue.isBlank()) {
            if (isCreate) {
                return StorageLocationType.ZONE;
            }
            return current != null ? current : StorageLocationType.ZONE;
        }
        try {
            return StorageLocationType.valueOf(typeValue.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Lo???i v??? tr?? kh??ng h???p l???.");
        }
    }

    private void validateHierarchy(StorageLocationType type, Long parentId, StorageLocation parent) {
        if (type == null) {
            throw new BadRequestException("Loại vị trí là bắt buộc.");
        }
        if (type == StorageLocationType.ZONE) {
            if (parentId != null) {
                throw new BadRequestException("ZONE không được có vị trí cha.");
            }
            return;
        }
        if (parentId == null || parent == null) {
            throw new BadRequestException("Vui lòng chọn vị trí cha.");
        }
        StorageLocationType parentType = parent.getType();
        if (type == StorageLocationType.SHELF && parentType != StorageLocationType.ZONE) {
            throw new BadRequestException("SHELF phải thuộc ZONE.");
        }
        if (type == StorageLocationType.BIN) {
            throw new BadRequestException("Hệ thống hiện chỉ hỗ trợ ZONE và SHELF.");
        }
    }

    private void ensureNoCircularHierarchy(Long currentId, Long parentId) {
        if (currentId == null || parentId == null) {
            return;
        }
        Long cursor = parentId;
        int depth = 0;
        while (cursor != null && depth < MAX_HIERARCHY_DEPTH) {
            if (cursor.equals(currentId)) {
                throw new BadRequestException("Không thể tạo vòng lặp phân cấp.");
            }
            Optional<StorageLocation> parent = storageLocationRepository.findById(cursor);
            if (parent.isEmpty()) {
                break;
            }
            cursor = parent.get().getParentId();
            depth++;
        }
        if (depth >= MAX_HIERARCHY_DEPTH) {
            throw new BadRequestException("Phân cấp vượt quá giới hạn cho phép.");
        }
    }

    private Long resolveZoneId(Long zoneId, Long warehouseId, Long currentZoneId, boolean isCreate) {
        if (zoneId != null) {
            StorageZone zone = storageZoneRepository.findById(zoneId)
                    .orElseThrow(() -> new BadRequestException("Zone không tồn tại."));
            if (!warehouseId.equals(zone.getWarehouseId())) {
                throw new BadRequestException("Zone không thuộc kho đã chọn.");
            }
            return zoneId;
        }
        if (!isCreate && currentZoneId != null) {
            return currentZoneId;
        }
        return storageZoneRepository.findFirstByWarehouseIdOrderByZoneIdAsc(warehouseId)
                .map(StorageZone::getZoneId)
                .orElseThrow(() -> new BadRequestException("Kho chưa có zone hợp lệ để gán vị trí."));
    }

    private String generateNextCode(Long warehouseId) {
        String prefix = "WH-" + warehouseId + "-LOC-";
        List<String> codes = storageLocationRepository.findLocationCodesByWarehouseId(warehouseId);
        int max = 0;
        if (codes != null) {
            for (String code : codes) {
                if (code == null || !code.startsWith(prefix)) {
                    continue;
                }
                String suffix = code.substring(prefix.length());
                try {
                    int value = Integer.parseInt(suffix);
                    if (value > max) {
                        max = value;
                    }
                } catch (NumberFormatException ignored) {
                    // ignore non-numeric suffix
                }
            }
        }
        int next = max + 1;
        String candidate = prefix + String.format("%03d", next);
        while (storageLocationRepository.findByLocationCode(candidate).isPresent()) {
            next++;
            candidate = prefix + String.format("%03d", next);
        }
        return candidate;
    }

    private StorageLocationView toView(StorageLocation location, StorageLocation parent) {
        StorageLocationView view = new StorageLocationView();
        view.setId(location.getLocationId());
        view.setCode(location.getLocationCode());
        view.setName(location.getLocationCode());
        view.setType(location.getType() != null ? location.getType().name() : null);
        view.setWarehouseId(location.getWarehouseId());
        view.setParentId(location.getParentId());
        view.setParentCode(parent != null ? parent.getLocationCode() : null);
        view.setParentName(parent != null ? parent.getLocationCode() : null);
        view.setCapacity(location.getCapacity());
        view.setStatus(location.getStatus());
        return view;
    }

    private String safeTrim(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
