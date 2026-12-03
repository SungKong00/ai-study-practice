package com.example.shop.product;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("""
            select p from Product p
            where (:name is null or p.name = :name)
              and (:maxPrice is null or p.price <= :maxPrice)
            """)
    List<Product> search(@Param("name") String name, @Param("maxPrice") Long maxPrice, Sort sort);
}
