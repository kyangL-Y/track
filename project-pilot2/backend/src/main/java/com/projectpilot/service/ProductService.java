package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Product;

import java.util.List;

/**
 * 产品服务接口
 */
public interface ProductService {

    /**
     * 分页查询产品列表
     */
    IPage<Product> getProductList(Page<Product> page, String search);

    /**
     * 根据ID获取产品详情
     */
    Product getProductById(Long id);

    /**
     * 创建产品
     */
    Product createProduct(Product product);

    /**
     * 更新产品
     */
    Product updateProduct(Long id, Product product);

    /**
     * 删除产品
     */
    void deleteProduct(Long id);

    /**
     * 批量删除产品
     */
    void deleteProducts(List<Long> ids);
}
