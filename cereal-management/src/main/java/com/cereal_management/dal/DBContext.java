package com.cereal_management.dal;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Database Context Class - DAL (Data Access Layer)
 * Lớp quản lý kết nối và ngữ cảnh cơ sở dữ liệu
 * 
 * Cung cấp:
 * - Kết nối trực tiếp tới cơ sở dữ liệu
 * - Quản lý session/transaction
 * - Cấu hình database context
 */
@Component
public class DBContext {

    @Autowired
    private DataSource dataSource;

    private Connection connection;

    /**
     * Lấy kết nối tới cơ sở dữ liệu
     * @return Connection object
     * @throws SQLException nếu không thể kết nối
     */
    public Connection getConnection() throws SQLException {
        if (this.connection == null || this.connection.isClosed()) {
            this.connection = dataSource.getConnection();
        }
        return this.connection;
    }

    /**
     * Đóng kết nối cơ sở dữ liệu
     * @throws SQLException nếu xảy ra lỗi
     */
    public void closeConnection() throws SQLException {
        if (this.connection != null && !this.connection.isClosed()) {
            this.connection.close();
        }
    }

    /**
     * Kiểm tra kết nối có hoạt động không
     * @return true nếu kết nối hoạt động, ngược lại false
     * @throws SQLException nếu xảy ra lỗi
     */
    public boolean isConnected() throws SQLException {
        return this.connection != null && !this.connection.isClosed();
    }

    /**
     * Bắt đầu transaction
     * @throws SQLException nếu xảy ra lỗi
     */
    public void beginTransaction() throws SQLException {
        Connection conn = getConnection();
        conn.setAutoCommit(false);
    }

    /**
     * Commit transaction
     * @throws SQLException nếu xảy ra lỗi
     */
    public void commit() throws SQLException {
        if (isConnected()) {
            getConnection().commit();
        }
    }

    /**
     * Rollback transaction
     * @throws SQLException nếu xảy ra lỗi
     */
    public void rollback() throws SQLException {
        if (isConnected()) {
            getConnection().rollback();
        }
    }

    /**
     * Thiết lập chế độ auto-commit
     * @param autoCommit true để bật auto-commit, false để tắt
     * @throws SQLException nếu xảy ra lỗi
     */
    public void setAutoCommit(boolean autoCommit) throws SQLException {
        if (isConnected()) {
            getConnection().setAutoCommit(autoCommit);
        }
    }

    /**
     * Lấy trạng thái DataSource
     * @return DataSource object
     */
    public DataSource getDataSource() {
        return this.dataSource;
    }
}
