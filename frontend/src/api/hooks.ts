import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { catalogApi } from './client'
import type {
    BulkUpdateProductsRequest,
    CreateDictionaryValueRequest,
    CreateProductRequest,
    ProductSearchParams,
    UpdateProductRequest,
} from './types'

export const queryKeys = {
    products: (params: ProductSearchParams) => ['products', params] as const,
    productDetails: (productId: number) => ['product', productId] as const,
    categoryTree: ['categories', 'tree'] as const,
    effectiveAttributes: (categoryId: number) => ['categories', categoryId, 'attributes'] as const,
    dictionaryAttributes: ['attributes', 'dictionary'] as const,
    dictionaryValues: (attributeId: number, query?: string) =>
        ['attributes', attributeId, 'values', query ?? ''] as const,
}

export function useProducts(params: ProductSearchParams) {
    return useQuery({
        queryKey: queryKeys.products(params),
        queryFn: () => catalogApi.searchProducts(params),
        placeholderData: keepPreviousData,
    })
}

export function useProductDetails(productId: number | null) {
    return useQuery({
        queryKey: queryKeys.productDetails(productId ?? 0),
        queryFn: () => catalogApi.getProductDetails(productId!),
        enabled: productId !== null,
    })
}

export function useCategoryTree() {
    return useQuery({
        queryKey: queryKeys.categoryTree,
        queryFn: catalogApi.getCategoryTree,
        staleTime: 5 * 60_000,
    })
}

export function useEffectiveAttributes(categoryId: number | null) {
    return useQuery({
        queryKey: queryKeys.effectiveAttributes(categoryId ?? 0),
        queryFn: () => catalogApi.getEffectiveAttributes(categoryId!),
        enabled: categoryId !== null,
        staleTime: 5 * 60_000,
    })
}

export function useDictionaryAttributes() {
    return useQuery({
        queryKey: queryKeys.dictionaryAttributes,
        queryFn: catalogApi.getDictionaryAttributes,
        staleTime: 5 * 60_000,
    })
}

export function useDictionaryValues(attributeId: number | null, query?: string) {
    return useQuery({
        queryKey: queryKeys.dictionaryValues(attributeId ?? 0, query),
        queryFn: () => catalogApi.searchDictionaryValues(attributeId!, query),
        enabled: attributeId !== null,
    })
}

export function useCreateProduct() {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: (payload: CreateProductRequest) => catalogApi.createProduct(payload),
        onSuccess: () => {
            void queryClient.invalidateQueries({ queryKey: ['products'] })
        },
    })
}

export function useUpdateProduct() {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: ({ productId, payload }: { productId: number; payload: UpdateProductRequest }) =>
            catalogApi.updateProduct(productId, payload),
        onSuccess: (updated) => {
            void queryClient.invalidateQueries({ queryKey: ['products'] })
            if (updated.id !== undefined) {
                queryClient.setQueryData(queryKeys.productDetails(updated.id), updated)
            }
        },
    })
}

export function useBulkUpdateProducts() {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: (payload: BulkUpdateProductsRequest) => catalogApi.bulkUpdateProducts(payload),
        onSuccess: () => {
            void queryClient.invalidateQueries({ queryKey: ['products'] })
        },
    })
}

export function useAddDictionaryValue() {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: ({
                         attributeId,
                         payload,
                     }: {
            attributeId: number
            payload: CreateDictionaryValueRequest
        }) => catalogApi.addDictionaryValue(attributeId, payload),
        onSuccess: (_created, variables) => {
            void queryClient.invalidateQueries({
                queryKey: ['attributes', variables.attributeId, 'values'],
            })
        },
    })
}