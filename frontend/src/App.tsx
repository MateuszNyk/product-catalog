import { Package, Plus, Search, X } from 'lucide-react'
import { useEffect, useState } from 'react'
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
import type { ProductStatus } from './api/types'
import { CategoryTree } from './components/CategoryTree'
import { ProductFormModal } from './components/ProductFormModal'

export function App() {
  const [searchInput, setSearchInput] = useState('')
  const [debouncedSearch, setDebouncedSearch] = useState('')
  const [categoryId, setCategoryId] = useState<number | undefined>(undefined)
  const [status, setStatus] = useState<ProductStatus | undefined>(undefined)

  // Filtr atrybutu słownikowego (JSONB)
  const [selectedDictAttrId, setSelectedDictAttrId] = useState<number | undefined>(undefined)
  const [selectedDictValueId, setSelectedDictValueId] = useState<number | undefined>(undefined)

  // Modal tworzenia / edycji produktu
  const [formModal, setFormModal] = useState<{ show: boolean; productId: number | null }>({
    show: false,
    productId: null,
  })

  const [page, setPage] = useState(0)
  const pageSize = 20

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedSearch(searchInput.trim())
      setPage(0)
    }, 300)
    return () => clearTimeout(timer)
  }, [searchInput])

  const categoriesQuery = useCategoryTree()
  const dictAttributesQuery = useDictionaryAttributes()
  const dictValuesQuery = useDictionaryValues(selectedDictAttrId ?? null)

  const selectedDictAttr = dictAttributesQuery.data?.find((a) => a.id === selectedDictAttrId)

  const productsQuery = useProducts({
    search: debouncedSearch || undefined,
    categoryId,
    status,
    attributeCode: selectedDictValueId !== undefined ? selectedDictAttr?.code : undefined,
    dictionaryValueId: selectedDictValueId,
    page,
    size: pageSize,
    sortBy: 'id',
    sortDir: 'desc',
  })

  const pageData = productsQuery.data
  const items = pageData?.content ?? []
  const totalPages = pageData?.totalPages ?? 0
  const totalElements = pageData?.totalElements ?? 0

  return (
      <div className="min-vh-100 bg-light">
        <Navbar bg="white" className="border-bottom mb-3">
          <Container fluid className="px-4">
            <Navbar.Brand className="d-flex align-items-center gap-2 fw-semibold">
              <Package size={20} />
              PIM Product Catalog
            </Navbar.Brand>
            <div className="d-flex align-items-center gap-3">
              <Badge bg="secondary" pill>
                Produktów: {totalElements.toLocaleString('pl-PL')}
              </Badge>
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
                        <th>ID</th>
                        <th>EAN</th>
                        <th>Nazwa produktu</th>
                        <th>Kategoria</th>
                        <th>Status</th>
                        <th>Atrybuty wym.</th>
                      </tr>
                      </thead>
                      <tbody>
                      {productsQuery.isLoading ? (
                          <tr>
                            <td colSpan={6} className="text-center py-4">
                              <Spinner animation="border" size="sm" className="me-2" />
                              Ładowanie produktów...
                            </td>
                          </tr>
                      ) : items.length === 0 ? (
                          <tr>
                            <td colSpan={6} className="text-center text-muted py-4">
                              Brak produktów spełniających kryteria.
                            </td>
                          </tr>
                      ) : (
                          items.map((item) => {
                            const filled = item.requiredAttributesFilled ?? 0
                            const total = item.requiredAttributesTotal ?? 0
                            const isComplete = total === 0 || filled >= total

                            return (
                                <tr
                                    key={item.id}
                                    style={{ cursor: 'pointer' }}
                                    onClick={() =>
                                        item.id !== undefined &&
                                        setFormModal({ show: true, productId: item.id })
                                    }
                                >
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
      </div>
  )
}

export default App