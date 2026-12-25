package com.warranty.warranty_service.config;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "catalog_seeds")
class CatalogSeed {
    @Id
    private String name;

    protected CatalogSeed() {}

    CatalogSeed(String name) { this.name = name; }
}
