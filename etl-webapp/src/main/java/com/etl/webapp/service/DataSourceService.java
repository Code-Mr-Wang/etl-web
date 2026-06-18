package com.etl.webapp.service;

import com.etl.webapp.entity.DataSourceEntity;
import com.etl.webapp.repository.DataSourceRepository;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 数据源管理服务 —— 密码加密存储，查询时脱敏。
 */
@Service
@Transactional
public class DataSourceService {

    private final DataSourceRepository repository;
    private final StringEncryptor encryptor;

    public DataSourceService(DataSourceRepository repository,
                             @Qualifier("jasyptStringEncryptor") StringEncryptor encryptor) {
        this.repository = repository;
        this.encryptor = encryptor;
    }

    /** 分页查询（可选按名称搜索） */
    @Transactional(readOnly = true)
    public Page<DataSourceEntity> list(String keyword, Pageable pageable) {
        Page<DataSourceEntity> page;
        if (keyword != null && !keyword.isBlank()) {
            page = repository.findByNameContainingIgnoreCase(keyword, pageable);
        } else {
            page = repository.findAll(pageable);
        }
        // 查询时不暴露密码
        page.forEach(this::maskPassword);
        return page;
    }

    /** 查询单个数据源 */
    @Transactional(readOnly = true)
    public Optional<DataSourceEntity> getById(Long id) {
        return repository.findById(id).map(entity -> {
            maskPassword(entity);
            return entity;
        });
    }

    /** 按插件类型查询 */
    @Transactional(readOnly = true)
    public List<DataSourceEntity> findByPluginId(String pluginId) {
        List<DataSourceEntity> list = repository.findByPluginId(pluginId);
        list.forEach(this::maskPassword);
        return list;
    }

    /** 创建数据源（密码加密） */
    public DataSourceEntity create(DataSourceEntity entity) {
        if (entity.getPassword() != null && !entity.getPassword().isBlank()) {
            entity.setPassword(encryptor.encrypt(entity.getPassword()));
        }
        return repository.save(entity);
    }

    /** 更新数据源（密码非空则重新加密，空则保留原值） */
    public DataSourceEntity update(Long id, DataSourceEntity update) {
        DataSourceEntity existing = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("数据源不存在: id=" + id));

        existing.setName(update.getName());
        existing.setPluginId(update.getPluginId());
        existing.setHost(update.getHost());
        existing.setPort(update.getPort());
        existing.setDatabaseName(update.getDatabaseName());
        existing.setUsername(update.getUsername());
        existing.setIcon(update.getIcon());
        existing.setDescription(update.getDescription());
        existing.setConfigJson(update.getConfigJson());

        // 密码非空则重新加密
        if (update.getPassword() != null && !update.getPassword().isBlank()) {
            existing.setPassword(encryptor.encrypt(update.getPassword()));
        }
        // update.getPassword() 为空则保留 existing 的已加密密码

        return repository.save(existing);
    }

    /** 删除数据源 */
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new IllegalArgumentException("数据源不存在: id=" + id);
        }
        repository.deleteById(id);
    }

    /** 获取解密后的密码（内部使用，如测试连接） */
    @Transactional(readOnly = true)
    public Optional<String> getDecryptedPassword(Long id) {
        return repository.findById(id).map(entity -> {
            String enc = entity.getPassword();
            if (enc != null && !enc.isBlank()) {
                return encryptor.decrypt(enc);
            }
            return "";
        });
    }

    // ── 私有方法 ──

    /** 脱敏密码（查询时隐藏中间字符） */
    private void maskPassword(DataSourceEntity entity) {
        String pwd = entity.getPassword();
        if (pwd != null && !pwd.isBlank()) {
            // 解密后脱敏
            String decrypted;
            try {
                decrypted = encryptor.decrypt(pwd);
            } catch (Exception e) {
                decrypted = pwd;
            }
            entity.setPassword(mask(decrypted));
        }
    }

    private static String mask(String raw) {
        if (raw == null || raw.length() < 2) return "******";
        int len = raw.length();
        if (len <= 4) return raw.charAt(0) + "***" + raw.charAt(len - 1);
        return raw.charAt(0) + "****" + raw.charAt(len - 1);
    }
}
