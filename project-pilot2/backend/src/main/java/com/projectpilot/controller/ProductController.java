package com.projectpilot.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.Result;
import com.projectpilot.entity.Product;
import com.projectpilot.service.ProductService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 产品控制器
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "产品管理", description = "产品目录与定价")
public class ProductController {

    private final ProductService productService;

    /**
     * 分页查询产品列表
     */
    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "15") Integer perPage,
            @RequestParam(required = false) String search
    ) {
        Page<Product> pageParam = new Page<>(page, perPage);
        return Result.success(productService.getProductList(pageParam, search));
    }

    /**
     * 获取产品详情
     */
    @GetMapping("/{id}")
    public Result<Product> detail(@PathVariable Long id) {
        return Result.success(productService.getProductById(id));
    }

    /**
     * 创建产品
     */
    @PostMapping
    public Result<Product> create(@RequestBody Product product) {
        return Result.success(productService.createProduct(product));
    }

    /**
     * 更新产品
     */
    @PutMapping("/{id}")
    public Result<Product> update(@PathVariable Long id, @RequestBody Product product) {
        return Result.success(productService.updateProduct(id, product));
    }

    /**
     * 删除产品
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        productService.deleteProduct(id);
        return Result.success();
    }

    /**
     * 批量删除产品
     */
    @DeleteMapping
    public Result<Void> batchDelete(@RequestBody List<Long> ids) {
        productService.deleteProducts(ids);
        return Result.success();
    }
}
