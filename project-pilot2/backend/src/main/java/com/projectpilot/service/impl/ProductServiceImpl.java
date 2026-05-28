package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Product;
import com.projectpilot.mapper.ProductMapper;
import com.projectpilot.service.SmartTableDataSyncService;
import com.projectpilot.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * 产品服务实现
 */
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductMapper productMapper;
    private final SmartTableDataSyncService dataSyncService;

    @Override
    public IPage<Product> getProductList(Page<Product> page, String search) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(search)) {
            wrapper.like(Product::getName, search)
                   .or()
                   .like(Product::getSku, search)
                   .or()
                   .like(Product::getDescription, search);
        }

        wrapper.orderByDesc(Product::getCreatedAt);

        return productMapper.selectPage(page, wrapper);
    }

    @Override
    public Product getProductById(Long id) {
        return productMapper.selectById(id);
    }

    @Override
    public Product createProduct(Product product) {
        // 默认库存为0
        if (product.getQuantity() == null) {
            product.setQuantity(0);
        }
        productMapper.insert(product);
        dataSyncService.syncProduct(product);
        return product;
    }

    @Override
    public Product updateProduct(Long id, Product product) {
        product.setId(id);
        productMapper.updateById(product);
        Product updated = productMapper.selectById(id);
        dataSyncService.syncProduct(updated);
        return updated;
    }

    @Override
    public void deleteProduct(Long id) {
        productMapper.deleteById(id);
        dataSyncService.removeSourceRecord("products", id);
    }

    @Override
    public void deleteProducts(List<Long> ids) {
        productMapper.deleteBatchIds(ids);
        if (ids != null) {
            ids.stream().filter(Objects::nonNull).distinct()
                    .forEach(id -> dataSyncService.removeSourceRecord("products", id));
        }
    }
}
