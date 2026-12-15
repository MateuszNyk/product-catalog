import { ArrowDown, ArrowUp, ArrowUpDown, Layers, Package, Plus, Search, X } from 'lucide-react'
import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  Alert,
  Badge,
  Button,
  ButtonGroup,
  Col,
  Container,
  Form,
  InputGroup,
  Navbar,
  Row,
  Spinner,
  Table,
} from 'react-bootstrap'
import {
  useCategoryTree,
  useDictionaryAttributes,
  useDictionaryValues,
  useProducts,
} from './api/hooks'
import type { ProductListFilter, ProductStatus } from './api/types'
import { BulkUpdateModal } from './components/BulkUpdateModal'
import { CategoryTree } from './components/CategoryTree'
import { ProductFormModal } from './components/ProductFormModal'

type SortField = 'id' | 'name' | 'updatedAt'
type SortDirection = 'asc' | 'desc'

interface UrlViewState {
  search: string
  categoryId?: number
  status?: ProductStatus
  attrId?: number
  dictValId?: number
  page: number
  sortBy: SortField
  sortDir: SortDirection
}

function parseUrlState(): UrlViewState {
  const params = new URLSearchParams(window.location.search)
  const rawStatus = params.get('status')
  const status: ProductStatus | undefined =
      rawStatus === 'ACTIVE' || rawStatus === 'DRAFT' ? rawStatus : undefined

  const rawSortBy = params.get('sortBy')
  const sortBy: SortField =
      rawSortBy === 'name' || rawSortBy === 'updatedAt' || rawSortBy === 'id' ? rawSortBy : 'updatedAt'

  const rawSortDir = params.get('sortDir')
  const sortDir: SortDirection = rawSortDir === 'asc' || rawSortDir === 'desc' ? rawSortDir : 'desc'

  const parseNum = (key: string): number | undefined => {
    const val = params.get(key)
    if (!val) return undefined
    const parsed = Number(val)
    return Number.isFinite(parsed) ? parsed : undefined
  }

  return {
    search: params.get('search') ?? '',
    categoryId: parseNum('categoryId'),
    status,
    attrId: parseNum('attrId'),
    dictValId: parseNum('dictValId'),
    page: Math.max(0, parseNum('page') ?? 0),
    sortBy,
    sortDir,
  }
}

function formatDateTime(iso?: string): string {
  if (!iso) return '—'
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return iso
  return date.toLocaleString('pl-PL', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

export function App() {
  const initial = useMemo(() => parseUrlState(), [])

  const [searchInput, setSearchInput] = useState(initial.search)
  const [debouncedSearch, setDebouncedSearch] = useState(initial.search.trim())
  const [categoryId, setCategoryId] = useState<number | undefined>(initial.categoryId)
  const [status, setStatus] = useState<ProductStatus | undefined>(initial.status)

  const [selectedDictAttrId, setSelectedDictAttrId] = useState<number | undefined>(initial.attrId)
  const [selectedDictValueId, setSelectedDictValueId] = useState<number | undefined>(initial.dictValId)

  const [page, setPage] = useState(initial.page)
  const [sortBy, setSortBy] = useState<SortField>(initial.sortBy)
  const [sortDir, setSortDir] = useState<SortDirection>(initial.sortDir)
  const pageSize = 20

  const [selectedIds, setSelectedIds] = useState<number[]>([])
  const [showBulkModal, setShowBulkModal] = useState(false)
  const [formModal, setFormModal] = useState<{ show: boolean; productId: number | null }>({
    show: false,
    productId: null,
  })

  // Debounce wyszukiwania
  useEffect(() => {
    const timer = setTimeout(() => {
      const trimmed = searchInput.trim()
      if (trimmed !== debouncedSearch) {
        setDebouncedSearch(trimmed)
        setPage(0)
      }
    }, 300)
    return () => clearTimeout(timer)
  }, [searchInput, debouncedSearch])

  // Synchronizacja stanu widoku z paskiem adresu URL
  useEffect(() => {
    const params = new URLSearchParams()
    if (debouncedSearch) params.set('search', debouncedSearch)
    if (categoryId !== undefined) params.set('categoryId', String(categoryId))
    if (status) params.set('status', status)
    if (selectedDictAttrId !== undefined) params.set('attrId', String(selectedDictAttrId))
    if (selectedDictValueId !== undefined) params.set('dictValId', String(selectedDictValueId))
    if (page > 0) params.set('page', String(page))
    if (sortBy !== 'updatedAt' || sortDir !== 'desc') {
      params.set('sortBy', sortBy)
      params.set('sortDir', sortDir)
    }

    const queryString = params.toString()
    const nextUrl = queryString ? `${window.location.pathname}?${queryString}` : window.location.pathname
    window.history.replaceState(null, '', nextUrl)
  }, [debouncedSearch, categoryId, status, selectedDictAttrId, selectedDictValueId, page, sortBy, sortDir])

  const categoriesQuery = useCategoryTree()
  const dictAttributesQuery = useDictionaryAttributes()
  const dictValuesQuery = useDictionaryValues(selectedDictAttrId ?? null)

  const selectedDictAttr = dictAttributesQuery.data?.find((a) => a.id === selectedDictAttrId)

  const activeFilter: ProductListFilter = useMemo(
      () => ({
        search: debouncedSearch || undefined,
        categoryId,
        status,
        attributeCode: selectedDictValueId !== undefined ? selectedDictAttr?.code : undefined,
        dictionaryValueId: selectedDictValueId,
      }),
      [debouncedSearch, categoryId, status, selectedDictValueId, selectedDictAttr?.code],
  )

  useEffect(() => {
    setSelectedIds([])
  }, [activeFilter])

  const productsQuery = useProducts({
    ...activeFilter,
    page,
    size: pageSize,
    sortBy,
    sortDir,
  })

  const pageData = productsQuery.data
  const items = pageData?.content ?? []
  const totalPages = pageData?.totalPages ?? 0
  const totalElements = pageData?.totalElements ?? 0

  const pageItemIds = useMemo(
      () => items.map((i) => i.id).filter((id): id is number => id !== undefined),
      [items],
  )
  const allPageSelected =
      pageItemIds.length > 0 && pageItemIds.every((id) => selectedIds.includes(id))

  const toggleSelectAllOnPage = () => {
    if (allPageSelected) {
      setSelectedIds((prev) => prev.filter((id) => !pageItemIds.includes(id)))
    } else {
      setSelectedIds((prev) => Array.from(new Set([...prev, ...pageItemIds])))
    }
  }

  const toggleSelectRow = (id: number) => {
    setSelectedIds((prev) =>
        prev.includes(id) ? prev.filter((itemId) => itemId !== id) : [...prev, id],
    )
  }

  const handleSort = useCallback(
      (field: SortField) => {
        if (sortBy === field) {
          setSortDir((prev) => (prev === 'asc' ? 'desc' : 'asc'))
        } else {
          setSortBy(field)
          setSortDir(field === 'name' ? 'asc' : 'desc')
        }
        setPage(0)
      },
      [sortBy],
  )

  const renderSortIcon = (field: SortField) => {
    if (sortBy !== field) return <ArrowUpDown size={13} className="ms-1 text-muted" />
    return sortDir === 'asc' ? (
        <ArrowUp size={13} className="ms-1 text-primary" />
    ) : (
        <ArrowDown size={13} className="ms-1 text-primary" />
    )
  }

  return (
      <div className="min-vh-100 bg-light">
        <Navbar bg="white" className="border-bottom mb-3">
          <Container fluid className="px-4">
            <Navbar.Brand className="d-flex align-items-center gap-2 fw-semibold">
              <Package size={20} />
              PIM Product Catalog
            </Navbar.Brand>
            <div className="d-flex align-items-center gap-2">
              <Badge bg="secondary" pill className="me-2">
                Produktów: {totalElements.toLocaleString('pl-PL')}
              </Badge>
              <Button
                  variant="outline-primary"
                  size="sm"
                  className="d-inline-flex align-items-center gap-1"
                  disabled={totalElements === 0 && selectedIds.length === 0}
                  onClick={() => setShowBulkModal(true)}
              >
                <Layers size={15} />
                {selectedIds.length > 0
                    ? `Masowa edycja (${selectedIds.length})`
                    : 'Masowa edycja (filtr)'}
              </Button>
              <Button
                  variant="primary"
                  size="sm"
                  className="d-inline-flex align-items-center gap-1"
                  onClick={() => setFormModal({ show: true, productId: null })}
              >
                <Plus size={15} />
                Dodaj produkt
              </Button>
            </div>
          </Container>
        </Navbar>

        <Container fluid className="px-4 pb-4">
          <Row className="g-3">
            <Col md={3} lg={3}>
              <CategoryTree
                  nodes={categoriesQuery.data ?? []}
                  selectedCategoryId={categoryId}
                  onSelect={(nextId) => {
                    setCategoryId(nextId)
                    setPage(0)
                  }}
                  isLoading={categoriesQuery.isLoading}
              />
            </Col>

            <Col md={9} lg={9}>
              <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
                <div className="d-flex flex-wrap align-items-center gap-2 flex-grow-1">
                  <InputGroup style={{ maxWidth: 320 }}>
                    <InputGroup.Text>
                      <Search size={15} />
                    </InputGroup.Text>
                    <Form.Control
                        placeholder="Szukaj po nazwie lub EAN..."
                        value={searchInput}
                        onChange={(e) => setSearchInput(e.target.value)}
                    />
                    {searchInput && (
                        <Button variant="outline-secondary" onClick={() => setSearchInput('')}>
                          <X size={15} />
                        </Button>
                    )}
                  </InputGroup>

                  <Form.Select
                      size="sm"
                      style={{ width: 190, height: 38 }}
                      value={selectedDictAttrId ?? ''}
                      onChange={(e) => {
                        const nextAttrId = e.target.value ? Number(e.target.value) : undefined
                        setSelectedDictAttrId(nextAttrId)
                        setSelectedDictValueId(undefined)
                        setPage(0)
                      }}
                  >
                    <option value="">Atrybut (wszystkie)</option>
                    {(dictAttributesQuery.data ?? []).map((attr) => (
                        <option key={attr.id} value={attr.id}>
                          {attr.name ?? attr.code}
                        </option>
                    ))}
                  </Form.Select>

                  {selectedDictAttrId !== undefined && (
                      <Form.Select
                          size="sm"
                          style={{ width: 190, height: 38 }}
                          value={selectedDictValueId ?? ''}
                          disabled={dictValuesQuery.isLoading}
                          onChange={(e) => {
                            const nextValId = e.target.value ? Number(e.target.value) : undefined
                            setSelectedDictValueId(nextValId)
                            setPage(0)
                          }}
                      >
                        <option value="">
                          {dictValuesQuery.isLoading ? 'Ładowanie...' : 'Wybierz wartość...'}
                        </option>
                        {(dictValuesQuery.data ?? []).map((val) => (
                            <option key={val.id} value={val.id}>
                              {val.valueText}
                            </option>
                        ))}
                      </Form.Select>
                  )}

                  {selectedDictAttrId !== undefined && (
                      <Button
                          variant="outline-secondary"
                          size="sm"
                          onClick={() => {
                            setSelectedDictAttrId(undefined)
                            setSelectedDictValueId(undefined)
                            setPage(0)
                          }}
                      >
                        Wyczyść atrybut
                      </Button>
                  )}
                </div>

                <ButtonGroup size="sm">
                  {(['ALL', 'ACTIVE', 'DRAFT'] as const).map((tab) => {
                    const isActive = (tab === 'ALL' && status === undefined) || status === tab
                    return (
                        <Button
                            key={tab}
                            variant={isActive ? 'primary' : 'outline-secondary'}
                            onClick={() => {
                              setStatus(tab === 'ALL' ? undefined : tab)
                              setPage(0)
                            }}
                        >
                          {tab === 'ALL' ? 'Wszystkie' : tab}
                        </Button>
                    )
                  })}
                </ButtonGroup>
              </div>

              {selectedIds.length > 0 && (
                  <div className="d-flex justify-content-between align-items-center bg-primary bg-opacity-10 border border-primary-subtle rounded px-3 py-2 mb-2 small">
                <span>
                  Zaznaczono produktów: <strong>{selectedIds.length}</strong>
                </span>
                    <div className="d-flex gap-2">
                      <Button
                          variant="outline-secondary"
                          size="sm"
                          onClick={() => setSelectedIds([])}
                      >
                        Odznacz wszystkie
                      </Button>
                      <Button
                          variant="primary"
                          size="sm"
                          onClick={() => setShowBulkModal(true)}
                      >
                        Edytuj zaznaczone
                      </Button>
                    </div>
                  </div>
              )}

              {productsQuery.isError ? (
                  <Alert variant="danger">
                    Nie udało się pobrać produktów:{' '}
                    {productsQuery.error instanceof Error
                        ? productsQuery.error.message
                        : 'Błąd połączenia z API'}
                  </Alert>
              ) : (
                  <div className="border rounded bg-white">
                    <Table hover responsive className="mb-0 align-middle">
                      <thead className="table-light">
                      <tr>
                        <th style={{ width: 38 }} onClick={(e) => e.stopPropagation()}>
                          <Form.Check
                              type="checkbox"
                              checked={allPageSelected}
                              disabled={pageItemIds.length === 0}
                              onChange={toggleSelectAllOnPage}
                              aria-label="Zaznacz wszystkie na stronie"
                          />
                        </th>
                        <th
                            style={{ cursor: 'pointer', userSelect: 'none' }}
                            onClick={() => handleSort('id')}
                        >
                          ID {renderSortIcon('id')}
                        </th>
                        <th>EAN</th>
                        <th
                            style={{ cursor: 'pointer', userSelect: 'none' }}
                            onClick={() => handleSort('name')}
                        >
                          Nazwa produktu {renderSortIcon('name')}
                        </th>
                        <th>Kategoria</th>
                        <th>Status</th>
                        <th>Atrybuty wym.</th>
                        <th
                            style={{ cursor: 'pointer', userSelect: 'none', whiteSpace: 'nowrap' }}
                            onClick={() => handleSort('updatedAt')}
                        >
                          Data modyfikacji {renderSortIcon('updatedAt')}
                        </th>
                      </tr>
                      </thead>
                      <tbody>
                      {productsQuery.isLoading ? (
                          <tr>
                            <td colSpan={8} className="text-center py-4">
                              <Spinner animation="border" size="sm" className="me-2" />
                              Ładowanie produktów...
                            </td>
                          </tr>
                      ) : items.length === 0 ? (
                          <tr>
                            <td colSpan={8} className="text-center text-muted py-4">
                              Brak produktów spełniających kryteria.
                            </td>
                          </tr>
                      ) : (
                          items.map((item) => {
                            const filled = item.requiredAttributesFilled ?? 0
                            const total = item.requiredAttributesTotal ?? 0
                            const isComplete = total === 0 || filled >= total
                            const isChecked = item.id !== undefined && selectedIds.includes(item.id)

                            return (
                                <tr
                                    key={item.id}
                                    style={{ cursor: 'pointer' }}
                                    className={isChecked ? 'table-active' : undefined}
                                    onClick={() =>
                                        item.id !== undefined &&
                                        setFormModal({ show: true, productId: item.id })
                                    }
                                >
                                  <td onClick={(e) => e.stopPropagation()}>
                                    <Form.Check
                                        type="checkbox"
                                        checked={isChecked}
                                        disabled={item.id === undefined}
                                        onChange={() => item.id !== undefined && toggleSelectRow(item.id)}
                                        aria-label={`Zaznacz produkt ${item.id}`}
                                    />
                                  </td>
                                  <td className="text-muted small">{item.id}</td>
                                  <td className="font-monospace small">{item.ean ?? '—'}</td>
                                  <td className="fw-medium">{item.name ?? '(brak nazwy)'}</td>
                                  <td className="text-secondary small">{item.categoryPathName ?? '—'}</td>
                                  <td>
                                    <Badge
                                        bg={item.status === 'ACTIVE' ? 'success' : 'warning'}
                                        text={item.status === 'ACTIVE' ? undefined : 'dark'}
                                    >
                                      {item.status ?? 'DRAFT'}
                                    </Badge>
                                  </td>
                                  <td>
                                    <Badge bg={isComplete ? 'success' : 'danger'} pill>
                                      {filled} / {total}
                                    </Badge>
                                  </td>
                                  <td className="text-muted small" style={{ whiteSpace: 'nowrap' }}>
                                    {formatDateTime((item as { updatedAt?: string }).updatedAt)}
                                  </td>
                                </tr>
                            )
                          })
                      )}
                      </tbody>
                    </Table>

                    <div className="d-flex justify-content-between align-items-center px-3 py-2 border-top">
                  <span className="text-muted small">
                    Strona <strong>{totalPages === 0 ? 0 : page + 1}</strong> z{' '}
                    <strong>{totalPages}</strong>
                  </span>
                      <div className="d-flex gap-2">
                        <Button
                            variant="outline-secondary"
                            size="sm"
                            disabled={page === 0 || productsQuery.isFetching}
                            onClick={() => setPage((p) => Math.max(0, p - 1))}
                        >
                          Poprzednia
                        </Button>
                        <Button
                            variant="outline-secondary"
                            size="sm"
                            disabled={page + 1 >= totalPages || productsQuery.isFetching}
                            onClick={() => setPage((p) => p + 1)}
                        >
                          Następna
                        </Button>
                      </div>
                    </div>
                  </div>
              )}
            </Col>
          </Row>
        </Container>

        <ProductFormModal
            show={formModal.show}
            productId={formModal.productId}
            categories={categoriesQuery.data ?? []}
            defaultCategoryId={categoryId}
            onClose={() => setFormModal({ show: false, productId: null })}
        />

        <BulkUpdateModal
            show={showBulkModal}
            selectedIds={selectedIds}
            activeFilter={activeFilter}
            totalFilteredCount={totalElements}
            categories={categoriesQuery.data ?? []}
            onClose={() => setShowBulkModal(false)}
            onSuccessClearSelection={() => setSelectedIds([])}
        />
      </div>
  )
}

export default App