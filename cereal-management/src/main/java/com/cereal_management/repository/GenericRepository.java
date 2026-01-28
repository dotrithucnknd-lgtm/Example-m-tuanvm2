package com.cereal_management.repository;

import java.io.Serializable;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * Generic Repository Interface - DAL (Data Access Layer) Cung cấp các phương
 * thức CRUD cơ bản cho các entity
 *
 * @param <T> Entity type
 * @param <ID> Primary Key type
 */
@NoRepositoryBean
public interface GenericRepository<T, ID extends Serializable> extends JpaRepository<T, ID> {

    /**
     * Tìm kiếm tất cả entity
     *
     * @return List tất cả entity
     */
    List<T> findAll();

    /**
     * Tìm kiếm entity theo ID
     *
     * @param id Primary Key
     * @return Optional entity
     */
    Optional<T> findById(ID id);

    /**
     * Lưu entity mới
     *
     * @param entity Entity cần lưu
     * @return Entity đã lưu
     */
    <S extends T> S save(S entity);

    /**
     * Cập nhật entity
     *
     * @param entity Entity cần cập nhật
     * @return Entity đã cập nhật
     */
    <S extends T> S saveAndFlush(S entity);

    /**
     * Xóa entity theo ID
     *
     * @param id Primary Key
     */
    void deleteById(ID id);

    /**
     * Xóa tất cả entity
     */
    void deleteAll();

    /**
     * Kiểm tra entity có tồn tại không
     *
     * @param id Primary Key
     * @return true nếu tồn tại, ngược lại false
     */
    boolean existsById(ID id);

    /**
     * Đếm số lượng entity
     *
     * @return Số lượng entity
     */
    long count();
}
