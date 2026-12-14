import type { components, operations } from './schema'

export type ProductStatus = 'DRAFT' | 'ACTIVE'
export type AttributeDataType = 'TEXT' | 'NUMBER' | 'BOOLEAN' | 'DICTIONARY'

export type ProductListItem = components['schemas']['ProductListItemDto']
export type ProductPage = components['schemas']['PageResponseDtoProductListItemDto']
export type ProductDetails = components['schemas']['ProductDetailsDto']
export type ProductAttributeValue = components['schemas']['ProductAttributeValueDto']
export type ProductAttributeInput = components['schemas']['ProductAttributeInput']
export type CreateProductRequest = components['schemas']['CreateProductRequest']
export type UpdateProductRequest = components['schemas']['UpdateProductRequest']

export type ProductListFilter = components['schemas']['ProductListFilter']
export type BulkUpdateProductsRequest = components['schemas']['BulkUpdateProductsRequest']
export type BulkUpdateResult = components['schemas']['BulkUpdateResultDto']

export type CategoryTreeNode = components['schemas']['CategoryTreeNodeDto']
export type CategoryAttribute = components['schemas']['CategoryAttributeDto']
export type AttributeSummary = components['schemas']['AttributeSummaryDto']
export type DictionaryValue = components['schemas']['DictionaryValueDto']
export type CreateDictionaryValueRequest = components['schemas']['CreateDictionaryValueRequest']

export type ProductSearchParams = NonNullable<operations['searchProducts']['parameters']['query']>