import { useEffect, useMemo, useState } from 'react'
import { Alert, Badge, Button, Col, Form, Modal, Row, Spinner } from 'react-bootstrap'
import { useBulkUpdateProducts, useDictionaryAttributes, useDictionaryValues } from '../api/hooks'
import type {
    BulkUpdateResult,
    CategoryTreeNode,
    ProductListFilter,
    ProductStatus,
} from '../api/types'

interface BulkUpdateModalProps {
    show: boolean
    selectedIds: number[]
    activeFilter: ProductListFilter
    totalFilteredCount: number
    categories: CategoryTreeNode[]
    onClose: () => void
    onSuccessClearSelection: () => void
}

const flattenCategories = (nodes: CategoryTreeNode[], prefix = ''): { id: number; label: string }[] =>
    nodes.flatMap((n) => {
        if (n.id === undefined) return []
        const label = prefix ? `${prefix} > ${n.name ?? ''}` : (n.name ?? '')
        return [{ id: n.id, label }, ...flattenCategories(n.children ?? [], label)]
    })

export function BulkUpdateModal({
                                    show,
                                    selectedIds,
                                    activeFilter,
                                    totalFilteredCount,
                                    categories,
                                    onClose,
                                    onSuccessClearSelection,
                                }: BulkUpdateModalProps) {
    const bulkMutation = useBulkUpdateProducts()
    const { data: dictAttrs = [] } = useDictionaryAttributes()

    const [scope, setScope] = useState<'SELECTED' | 'FILTER'>('SELECTED')
    const [status, setStatus] = useState<ProductStatus | ''>('')
    const [categoryId, setCategoryId] = useState<number | ''>('')
    const [attributeId, setAttributeId] = useState<number | ''>('')
    const [dictValueIds, setDictValueIds] = useState<number[]>([])
    const [error, setError] = useState<string | null>(null)
    const [result, setResult] = useState<BulkUpdateResult | null>(null)

    const flatCategories = useMemo(() => flattenCategories(categories), [categories])
    const selectedAttr = dictAttrs.find((a) => a.id === attributeId)
    const { data: dictValues = [], isLoading: loadingValues } = useDictionaryValues(
        attributeId === '' ? null : attributeId,
    )

    useEffect(() => {
        if (!show) return
        setScope(selectedIds.length > 0 ? 'SELECTED' : 'FILTER')
        setStatus('')
        setCategoryId('')
        setAttributeId('')
        setDictValueIds([])
        setError(null)
        setResult(null)
        bulkMutation.reset()
    }, [show])

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault()
        setError(null)

        if (!status && categoryId === '' && attributeId === '') {
            return setError('Wybierz przynajmniej jedną zmianę: status, kategorię lub atrybut.')
        }
        if (attributeId !== '' && dictValueIds.length === 0) {
            return setError('Wybierz wartość dla wybranego atrybutu słownikowego.')
        }

        try {
            const res = await bulkMutation.mutateAsync({
                ...(scope === 'SELECTED' ? { productIds: selectedIds } : { filter: activeFilter }),
                ...(status ? { status } : {}),
                ...(categoryId !== '' ? { categoryId: Number(categoryId) } : {}),
                ...(attributeId !== ''
                    ? { attributeValue: { attributeId: Number(attributeId), dictionaryValueIds: dictValueIds } }
                    : {}),
            })
            setResult(res)
            if (scope === 'SELECTED' && (res.updatedCount ?? 0) > 0) onSuccessClearSelection()
        } catch (err) {
            setError(err instanceof Error ? err.message : 'Błąd podczas masowej aktualizacji.')
        }
    }

    return (
        <Modal show={show} onHide={onClose} size="lg" centered>
            <Modal.Header closeButton>
                <Modal.Title className="fs-5">Masowa aktualizacja produktów</Modal.Title>
            </Modal.Header>

            <Form onSubmit={handleSubmit}>
                <Modal.Body>
                    {error && <Alert variant="danger">{error}</Alert>}

                    {result && (
                        <Alert variant={(result.skippedCount ?? 0) > 0 ? 'warning' : 'success'}>
                            <div className="d-flex flex-wrap gap-2 mb-1">
                                <Badge bg="secondary">Dopasowano: {result.totalMatched ?? 0}</Badge>
                                <Badge bg="success">Zaktualizowano: {result.updatedCount ?? 0}</Badge>
                                <Badge bg={(result.skippedCount ?? 0) > 0 ? 'danger' : 'secondary'}>
                                    Pominięto: {result.skippedCount ?? 0}
                                </Badge>
                            </div>
                            {!!result.sampleErrors?.length && (
                                <ul className="mb-0 ps-3 mt-2 small font-monospace">
                                    {result.sampleErrors.map((msg, i) => (
                                        <li key={i}>{msg}</li>
                                    ))}
                                </ul>
                            )}
                        </Alert>
                    )}

                    <Form.Group className="mb-3">
                        <Form.Label className="fw-semibold">1. Zakres produktów</Form.Label>
                        <div className="p-2 border rounded bg-light d-flex flex-column gap-1">
                            <Form.Check
                                type="radio"
                                id="scope-selected"
                                disabled={selectedIds.length === 0 || bulkMutation.isPending}
                                checked={scope === 'SELECTED'}
                                onChange={() => setScope('SELECTED')}
                                label={<>Zaznaczone wiersze na liście (<strong>{selectedIds.length}</strong>)</>}
                            />
                            <Form.Check
                                type="radio"
                                id="scope-filter"
                                disabled={totalFilteredCount === 0 || bulkMutation.isPending}
                                checked={scope === 'FILTER'}
                                onChange={() => setScope('FILTER')}
                                label={<>Wszystkie z aktywnego filtra (<strong>{totalFilteredCount.toLocaleString('pl-PL')}</strong>)</>}
                            />
                        </div>
                    </Form.Group>

                    <div className="fw-semibold mb-2">2. Zmiany do zastosowania (opcjonalne)</div>
                    <Row className="g-3 mb-3">
                        <Col md={4}>
                            <Form.Label className="small text-muted">Status</Form.Label>
                            <Form.Select value={status} disabled={bulkMutation.isPending} onChange={(e) => setStatus(e.target.value as ProductStatus | '')}>
                                <option value="">— Bez zmian —</option>
                                <option value="ACTIVE">ACTIVE</option>
                                <option value="DRAFT">DRAFT</option>
                            </Form.Select>
                        </Col>
                        <Col md={8}>
                            <Form.Label className="small text-muted">Kategoria</Form.Label>
                            <Form.Select value={categoryId} disabled={bulkMutation.isPending} onChange={(e) => setCategoryId(e.target.value ? Number(e.target.value) : '')}>
                                <option value="">— Bez zmian —</option>
                                {flatCategories.map((c) => (
                                    <option key={c.id} value={c.id}>{c.label}</option>
                                ))}
                            </Form.Select>
                        </Col>
                    </Row>

                    <Row className="g-3">
                        <Col md={5}>
                            <Form.Label className="small text-muted">Atrybut słownikowy</Form.Label>
                            <Form.Select
                                value={attributeId}
                                disabled={bulkMutation.isPending}
                                onChange={(e) => {
                                    setAttributeId(e.target.value ? Number(e.target.value) : '')
                                    setDictValueIds([])
                                }}
                            >
                                <option value="">— Bez zmian —</option>
                                {dictAttrs.map((a) => (
                                    <option key={a.id} value={a.id}>{a.name ?? a.code}</option>
                                ))}
                            </Form.Select>
                        </Col>

                        {attributeId !== '' && (
                            <Col md={7}>
                                <Form.Label className="small text-muted">
                                    Wartość {selectedAttr?.multivalued ? '(wielokrotny wybór)' : '(pojedynczy wybór)'}
                                </Form.Label>
                                {loadingValues ? (
                                    <div className="py-2 text-muted small"><Spinner animation="border" size="sm" className="me-2" />Ładowanie...</div>
                                ) : selectedAttr?.multivalued ? (
                                    <div className="border rounded p-2 bg-white" style={{ maxHeight: 140, overflowY: 'auto' }}>
                                        {dictValues.map((v) => v.id !== undefined && (
                                            <Form.Check
                                                key={v.id}
                                                type="checkbox"
                                                id={`bulk-val-${v.id}`}
                                                label={v.valueText}
                                                checked={dictValueIds.includes(v.id)}
                                                disabled={bulkMutation.isPending}
                                                onChange={() =>
                                                    setDictValueIds((prev) =>
                                                        prev.includes(v.id!) ? prev.filter((id) => id !== v.id) : [...prev, v.id!],
                                                    )
                                                }
                                            />
                                        ))}
                                    </div>
                                ) : (
                                    <Form.Select
                                        value={dictValueIds[0] ?? ''}
                                        disabled={bulkMutation.isPending}
                                        onChange={(e) => setDictValueIds(e.target.value ? [Number(e.target.value)] : [])}
                                    >
                                        <option value="">-- Wybierz wartość --</option>
                                        {dictValues.map((v) => (
                                            <option key={v.id} value={v.id}>{v.valueText}</option>
                                        ))}
                                    </Form.Select>
                                )}
                            </Col>
                        )}
                    </Row>
                </Modal.Body>

                <Modal.Footer>
                    <Button variant="outline-secondary" onClick={onClose} disabled={bulkMutation.isPending}>Zamknij</Button>
                    <Button variant="primary" type="submit" disabled={bulkMutation.isPending}>
                        {bulkMutation.isPending ? <><Spinner animation="border" size="sm" className="me-2" />Przetwarzanie...</> : 'Wykonaj aktualizację'}
                    </Button>
                </Modal.Footer>
            </Form>
        </Modal>
    )
}