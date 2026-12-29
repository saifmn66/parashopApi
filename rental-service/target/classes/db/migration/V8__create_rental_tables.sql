CREATE TABLE IF NOT EXISTS rental_materials (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(1000) NULL,
    brand VARCHAR(100) NULL,
    category VARCHAR(100) NOT NULL,
    image_url VARCHAR(500) NULL,
    daily_price DECIMAL(12, 2) NOT NULL,
    weekly_price DECIMAL(12, 2) NULL,
    monthly_price DECIMAL(12, 2) NULL,
    deposit_amount DECIMAL(12, 2) NOT NULL,
    total_quantity INT NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_rental_materials PRIMARY KEY (id),
    CONSTRAINT uk_rental_materials_name UNIQUE (name),
    INDEX idx_rental_materials_category (category),
    INDEX idx_rental_materials_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS rentals (
    id BIGINT NOT NULL AUTO_INCREMENT,
    customer_id VARCHAR(100) NOT NULL,
    material_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    daily_price_at_booking DECIMAL(12, 2) NOT NULL,
    total_price DECIMAL(12, 2) NOT NULL,
    deposit_amount DECIMAL(12, 2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    notes VARCHAR(1000) NULL,
    expires_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_rentals PRIMARY KEY (id),
    CONSTRAINT fk_rentals_material FOREIGN KEY (material_id)
        REFERENCES rental_materials (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_rentals_customer_id (customer_id),
    INDEX idx_rentals_material_dates (material_id, start_date, end_date),
    INDEX idx_rentals_status (status),
    INDEX idx_rentals_end_date (end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS rental_material_units (
    id BIGINT NOT NULL AUTO_INCREMENT,
    material_id BIGINT NOT NULL,
    serial_number VARCHAR(100) NOT NULL,
    condition_note VARCHAR(255) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_rental_material_units PRIMARY KEY (id),
    CONSTRAINT uk_rental_material_units_serial UNIQUE (serial_number),
    CONSTRAINT fk_rental_units_material FOREIGN KEY (material_id)
        REFERENCES rental_materials (id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_rental_units_material_id (material_id),
    INDEX idx_rental_units_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
