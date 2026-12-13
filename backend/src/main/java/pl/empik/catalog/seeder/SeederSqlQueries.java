package pl.empik.catalog.seeder;

final class SeederSqlQueries {

    private SeederSqlQueries() {
    }

    static final String COUNT_CATEGORIES = "SELECT COUNT(*) FROM categories";

    static final String INSERT_CATEGORY = """
            INSERT INTO categories (id, name, slug, parent_id, path, level, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, NOW(), NOW())
            """;

    static final String INSERT_ATTRIBUTE = """
            INSERT INTO attribute_definitions (id, code, name, data_type, multivalued, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, NOW(), NOW())
            """;

    static final String INSERT_CATEGORY_ATTRIBUTE = """
            INSERT INTO category_attributes (category_id, attribute_id, required, created_at, updated_at)
            VALUES (?, ?, ?, NOW(), NOW())
            """;

    static final String INSERT_DICTIONARY_VALUE = """
            INSERT INTO dictionary_values (id, attribute_id, value_text, normalized_value, created_at, updated_at)
            VALUES (?, ?, ?, ?, NOW(), NOW())
            """;

    static final String INSERT_PRODUCT = """
            INSERT INTO products (
                id, ean, name, category_id, status,
                required_attributes_total, required_attributes_filled,
                attributes_json, version, created_at, updated_at
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?::jsonb, 0, ?, ?)
            """;

    static final String INSERT_PRODUCT_ATTRIBUTE = """
            INSERT INTO product_attributes (product_id, attribute_id, dictionary_value_id, raw_value, created_at, updated_at)
            VALUES (?, ?, ?, ?, NOW(), NOW())
            """;

    static final String ANALYZE_TABLES = """
            ANALYZE categories;
            ANALYZE dictionary_values;
            ANALYZE products;
            ANALYZE product_attributes;
            """;

    static String resetSequence(String tableName) {
        return "SELECT setval(pg_get_serial_sequence('" + tableName + "', 'id'), COALESCE((SELECT MAX(id) FROM " + tableName + "), 1))";
    }
}