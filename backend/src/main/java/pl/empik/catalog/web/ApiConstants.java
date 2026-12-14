package pl.empik.catalog.web;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ApiConstants {

    public static final class Categories {
        public static final String BASE_PATH = "/api/categories";
        public static final String TREE_PATH = "/tree";
        public static final String ATTRIBUTES_PATH = "/{categoryId}/attributes";

        public static final String TAG_NAME = "Categories";
        public static final String TAG_DESC = "Category tree management and inherited attributes";
        public static final String GET_TREE = "Get full category tree";
        public static final String GET_ATTRIBUTES = "Get effective category attributes (direct and inherited)";
    }

    public static final class Attributes {
        public static final String BASE_PATH = "/api/attributes";
        public static final String DICTIONARY_PATH = "/dictionary";
        public static final String VALUES_PATH = "/{attributeId}/values";

        public static final String TAG_NAME = "Attributes & Dictionary";
        public static final String TAG_DESC = "Attribute definitions and large dictionaries";
        public static final String GET_DICTIONARY_ATTRS = "Get dictionary attributes";
        public static final String SEARCH_VALUES = "Search dictionary values for an attribute";
        public static final String ADD_VALUE = "Add a new dictionary value directly from the product form";
    }

    public static final class Products {
        public static final String BASE_PATH = "/api/products";
        public static final String DETAILS_PATH = "/{productId}";

        public static final String TAG_NAME = "Products";
        public static final String TAG_DESC = "Product catalog search, details, creation, editing and bulk updates";
        public static final String SEARCH_PRODUCTS = "Search and filter paginated product list";
        public static final String GET_PRODUCT_DETAILS = "Get product details with effective category attributes";
        public static final String CREATE_PRODUCT = "Create a new product (DRAFT or ACTIVE)";
        public static final String UPDATE_PRODUCT = "Update an existing product with optimistic locking";
        public static final String BULK_UPDATE_PATH = "/bulk-update";
        public static final String BULK_UPDATE_PRODUCTS = "Bulk update products by IDs or active search filter";
    }
}