import type {
    AttributeSummary,
    BulkUpdateProductsRequest,
    BulkUpdateResult,
    CategoryAttribute,
    CategoryTreeNode,
    CreateDictionaryValueRequest,
    CreateProductRequest,
    DictionaryValue,
    ProductDetails,
    ProductPage,
    ProductSearchParams,
    UpdateProductRequest,
} from './types'

export class ApiError extends Error {
    readonly status: number
    readonly code?: string
    readonly details?: unknown

    constructor(status: number, message: string, code?: string, details?: unknown) {
        super(message)
        this.name = 'ApiError'
        this.status = status
        this.code = code
        this.details = details
    }
}

async function request<T>(url: string, init?: RequestInit): Promise<T> {
    const response = await fetch(url, {
        ...init,
        headers: {
            'Content-Type': 'application/json',
            ...init?.headers,
        },
    })

    if (!response.ok) {
        let message = `Request failed with status ${response.status}`
        let code: string | undefined
        let body: unknown

        try {
            body = await response.json()
            if (body && typeof body === 'object') {
                const record = body as Record<string, unknown>
                if (typeof record.message === 'string') message = record.message
                else if (typeof record.detail === 'string') message = record.detail
                else if (typeof record.error === 'string') message = record.error

                if (typeof record.code === 'string') code = record.code
                else if (typeof record.errorCode === 'string') code = record.errorCode
            }
        } catch {
            // ignore non-JSON error body
        }

        throw new ApiError(response.status, message, code, body)
    }

    return (await response.json()) as T
}

function buildQueryString(params: Record<string, string | number | undefined>): string {
    const searchParams = new URLSearchParams()
    for (const [key, value] of Object.entries(params)) {
        if (value !== undefined && value !== '') {
            searchParams.set(key, String(value))
        }
    }
    const serialized = searchParams.toString()
    return serialized ? `?${serialized}` : ''
}

export const catalogApi = {
    searchProducts(params: ProductSearchParams): Promise<ProductPage> {
        const query = buildQueryString({
            search: params.search,
            categoryId: params.categoryId,
            status: params.status,
            attributeCode: params.attributeCode,
            dictionaryValueId: params.dictionaryValueId,
            page: params.page,
            size: params.size,
            sortBy: params.sortBy,
            sortDir: params.sortDir,
        })
        return request<ProductPage>(`/api/products${query}`)
    },

    getProductDetails(productId: number): Promise<ProductDetails> {
        return request<ProductDetails>(`/api/products/${productId}`)
    },

    createProduct(payload: CreateProductRequest): Promise<ProductDetails> {
        return request<ProductDetails>('/api/products', {
            method: 'POST',
            body: JSON.stringify(payload),
        })
    },

    updateProduct(productId: number, payload: UpdateProductRequest): Promise<ProductDetails> {
        return request<ProductDetails>(`/api/products/${productId}`, {
            method: 'PUT',
            body: JSON.stringify(payload),
        })
    },

    bulkUpdateProducts(payload: BulkUpdateProductsRequest): Promise<BulkUpdateResult> {
        return request<BulkUpdateResult>('/api/products/bulk-update', {
            method: 'POST',
            body: JSON.stringify(payload),
        })
    },

    getCategoryTree(): Promise<CategoryTreeNode[]> {
        return request<CategoryTreeNode[]>('/api/categories/tree')
    },

    getEffectiveAttributes(categoryId: number): Promise<CategoryAttribute[]> {
        return request<CategoryAttribute[]>(`/api/categories/${categoryId}/attributes`)
    },

    getDictionaryAttributes(): Promise<AttributeSummary[]> {
        return request<AttributeSummary[]>('/api/attributes/dictionary')
    },

    searchDictionaryValues(attributeId: number, query?: string): Promise<DictionaryValue[]> {
        const qs = buildQueryString({ query })
        return request<DictionaryValue[]>(`/api/attributes/${attributeId}/values${qs}`)
    },

    addDictionaryValue(
        attributeId: number,
        payload: CreateDictionaryValueRequest,
    ): Promise<DictionaryValue> {
        return request<DictionaryValue>(`/api/attributes/${attributeId}/values`, {
            method: 'POST',
            body: JSON.stringify(payload),
        })
    },
}