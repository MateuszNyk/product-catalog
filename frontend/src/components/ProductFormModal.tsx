import { useEffect, useMemo, useState } from 'react'
import { Alert, Badge, Button, Col, Form, InputGroup, Modal, Row, Spinner } from 'react-bootstrap'
import { ApiError } from '../api/client'
import {
    useAddDictionaryValue,
    useCreateProduct,
    useDictionaryValues,
    useEffectiveAttributes,
    useProductDetails,
    useUpdateProduct,
} from '../api/hooks'
import type { CategoryTreeNode, ProductStatus } from '../api/types'

interface Props {
    show: boolean
    productId: number | null
    categories: CategoryTreeNode[]
    defaultCategoryId?: number
    onClose: () => void
}

type DraftMap = Record<number, { raw?: string; dictIds?: number[] }>

const flattenCategories = (nodes: CategoryTreeNode[], prefix = ''): { id: number; label: string }[] =>
    nodes.flatMap((n) => {
        if (n.id === undefined) return []
        const label = prefix ? `${prefix} > ${n.name ?? ''}` : (n.name ?? '')
        return [{ id: n.id, label }, ...flattenCategories(n.children ?? [], label)]
    })

function DictionaryField({
                             attributeId,
                             multivalued,
                             selectedIds,
                             onChange,
                         }: {
    attributeId: number
    multivalued: boolean
    selectedIds: number[]
    onChange: (ids: number[]) => void
}) {
    const { data: options = [], isLoading } = useDictionaryValues(attributeId)
    const addValue = useAddDictionaryValue()
    const [newText, setNewText] = useState('')
    const [adding, setAdding] = useState(false)

    if (isLoading) return <Spinner animation="border" size="sm" />

    const handleAdd = async () => {
        if (!newText.trim()) return
        const created = await addValue.mutateAsync({ attributeId, payload: { valueText: newText.trim() } })
        setNewText('')
        setAdding(false)
        if (created?.id !== undefined) {
            onChange(multivalued ? [...new Set([...selectedIds, created.id])] : [created.id])
        }
    }

    return (
        <>
            {multivalued ? (
                <div className="border rounded p-2 bg-light" style={{ maxHeight: 130, overflowY: 'auto' }}>
                    {options.map((o) => (
                        <Form.Check
                            key={o.id}
                            type="checkbox"
                            label={o.valueText}
                            checked={selectedIds.includes(o.id!)}
                            onChange={(e) =>
                                onChange(
                                    e.target.checked
                                        ? [...selectedIds, o.id!]
                                        : selectedIds.filter((id) => id !== o.id),
                                )
                            }
                        />
                    ))}
                </div>
            ) : (
                <Form.Select
                    value={selectedIds[0] ?? ''}
                    onChange={(e) => onChange(e.target.value ? [Number(e.target.value)] : [])}
                >
                    <option value="">-- Wybierz --</option>
                    {options.map((o) => (
                        <option key={o.id} value={o.id}>
                            {o.valueText}
                        </option>
                    ))}
                </Form.Select>
            )}

            {adding ? (
                <InputGroup size="sm" className="mt-1">
                    <Form.Control
                        placeholder="Nowa wartość..."
                        value={newText}
                        onChange={(e) => setNewText(e.target.value)}
                    />
                    <Button variant="outline-primary" disabled={addValue.isPending} onClick={() => void handleAdd()}>
                        Dodaj
                    </Button>
                    <Button variant="outline-secondary" onClick={() => setAdding(false)}>
                        Anuluj
                    </Button>
                </InputGroup>
            ) : (
                <Button variant="link" size="sm" className="p-0 mt-1" onClick={() => setAdding(true)}>
                    + Nowa wartość słownika
                </Button>
            )}
        </>
    )
}

export function ProductFormModal({ show, productId, categories, defaultCategoryId, onClose }: Props) {
    const isEdit = productId !== null
    const flatCategories = useMemo(() => flattenCategories(categories), [categories])

    const detailsQuery = useProductDetails(isEdit ? productId : null)
    const [ean, setEan] = useState('')
    const [name, setName] = useState('')
    const [categoryId, setCategoryId] = useState<number | undefined>(defaultCategoryId)
    const [status, setStatus] = useState<ProductStatus>('DRAFT')
    const [drafts, setDrafts] = useState<DraftMap>({})
    const [error, setError] = useState<string | null>(null)
    const [conflict, setConflict] = useState(false)

    const catAttrsQuery = useEffectiveAttributes(!isEdit ? (categoryId ?? null) : null)
    const createMut = useCreateProduct()
    const updateMut = useUpdateProduct()

    useEffect(() => {
        if (!show) return
        setError(null)
        setConflict(false)

        if (!isEdit) {
            setEan('')
            setName('')
            setCategoryId(defaultCategoryId ?? flatCategories[0]?.id)
            setStatus('DRAFT')
            setDrafts({})
            return
        }

        const d = detailsQuery.data
        if (!d) return
        setEan(d.ean ?? '')
        setName(d.name ?? '')
        setCategoryId(d.categoryId)
        setStatus(d.status ?? 'DRAFT')

        const next: DraftMap = {}
        for (const a of d.attributes ?? []) {
            if (a.attributeId !== undefined) {
                next[a.attributeId] = {
                    raw: a.rawValue ?? '',
                    dictIds: (a.dictionaryValues ?? []).map((v) => v.id!).filter((id) => id !== undefined),
                }
            }
        }
        setDrafts(next)
    }, [show, isEdit, detailsQuery.data, defaultCategoryId, flatCategories])

    const defs = (isEdit ? detailsQuery.data?.attributes : catAttrsQuery.data) ?? []

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault()
        if (!categoryId) return
        setError(null)
        setConflict(false)

        const attributes = defs
            .filter((d) => d.attributeId !== undefined)
            .map((d) => {
                const cur = drafts[d.attributeId!]
                return d.dataType === 'DICTIONARY'
                    ? { attributeId: d.attributeId!, dictionaryValueIds: cur?.dictIds ?? [] }
                    : { attributeId: d.attributeId!, rawValue: cur?.raw?.trim() || undefined }
            })

        try {
            if (!isEdit) {
                await createMut.mutateAsync({ ean: ean.trim(), name: name.trim(), categoryId, status, attributes })
            } else {
                await updateMut.mutateAsync({
                    productId,
                    payload: {
                        ean: ean.trim(),
                        name: name.trim(),
                        categoryId,
                        status,
                        version: detailsQuery.data!.version!,
                        attributes,
                    },
                })
            }
            onClose()
        } catch (err) {
            const isOptimisticConflict =
                isEdit &&
                err instanceof ApiError &&
                err.status === 409 &&
                (err.code === 'OPTIMISTIC_LOCK_CONFLICT' || !err.code)

            if (isOptimisticConflict) {
                setConflict(true)
                setError('Konflikt wersji (409): produkt został zmieniony w tle. Odśwież dane.')
            } else {
                setError(err instanceof Error ? err.message : 'Błąd zapisu produktu.')
            }
        }
    }

    const loading = isEdit ? detailsQuery.isLoading : catAttrsQuery.isLoading
    const saving = createMut.isPending || updateMut.isPending

    return (
        <Modal show={show} onHide={onClose} size="lg">
            <Form onSubmit={(e) => void handleSubmit(e)}>
                <Modal.Header closeButton>
                    <Modal.Title className="fs-5">
                        {isEdit ? `Edycja produktu #${productId}` : 'Nowy produkt'}{' '}
                        {isEdit && detailsQuery.data?.version !== undefined && (
                            <Badge bg="secondary">v{detailsQuery.data.version}</Badge>
                        )}
                    </Modal.Title>
                </Modal.Header>

                <Modal.Body>
                    {error && (
                        <Alert variant="danger" className="d-flex justify-content-between align-items-center">
                            <span>{error}</span>
                            {conflict && (
                                <Button size="sm" variant="outline-danger" onClick={() => void detailsQuery.refetch()}>
                                    Odśwież
                                </Button>
                            )}
                        </Alert>
                    )}

                    {loading ? (
                        <Spinner animation="border" size="sm" />
                    ) : (
                        <>
                            <Row className="g-2 mb-3">
                                <Col md={4}>
                                    <Form.Label className="small fw-semibold">EAN *</Form.Label>
                                    <Form.Control required value={ean} onChange={(e) => setEan(e.target.value)} />
                                </Col>
                                <Col md={5}>
                                    <Form.Label className="small fw-semibold">Nazwa *</Form.Label>
                                    <Form.Control required value={name} onChange={(e) => setName(e.target.value)} />
                                </Col>
                                <Col md={3}>
                                    <Form.Label className="small fw-semibold">Status</Form.Label>
                                    <Form.Select value={status} onChange={(e) => setStatus(e.target.value as ProductStatus)}>
                                        <option value="DRAFT">DRAFT</option>
                                        <option value="ACTIVE">ACTIVE</option>
                                    </Form.Select>
                                </Col>
                            </Row>

                            <Form.Group className="mb-3">
                                <Form.Label className="small fw-semibold">Kategoria *</Form.Label>
                                <Form.Select
                                    required
                                    disabled={isEdit}
                                    value={categoryId ?? ''}
                                    onChange={(e) => {
                                        setCategoryId(Number(e.target.value) || undefined)
                                        setDrafts({})
                                    }}
                                >
                                    <option value="">-- Wybierz --</option>
                                    {flatCategories.map((c) => (
                                        <option key={c.id} value={c.id}>
                                            {c.label}
                                        </option>
                                    ))}
                                </Form.Select>
                            </Form.Group>

                            <Row className="g-3">
                                {defs.map((d) => {
                                    const id = d.attributeId!
                                    const cur = drafts[id]
                                    return (
                                        <Col md={6} key={id}>
                                            <Form.Label className="small fw-semibold">
                                                {d.name ?? d.code} {d.required && <span className="text-danger">*</span>}{' '}
                                                {d.inherited && <Badge bg="secondary">Dziedziczony</Badge>}
                                            </Form.Label>
                                            {d.dataType === 'DICTIONARY' ? (
                                                <DictionaryField
                                                    attributeId={id}
                                                    multivalued={Boolean(d.multivalued)}
                                                    selectedIds={cur?.dictIds ?? []}
                                                    onChange={(dictIds) => setDrafts((p) => ({ ...p, [id]: { ...p[id], dictIds } }))}
                                                />
                                            ) : d.dataType === 'BOOLEAN' ? (
                                                <Form.Select
                                                    value={cur?.raw ?? ''}
                                                    onChange={(e) => setDrafts((p) => ({ ...p, [id]: { ...p[id], raw: e.target.value } }))}
                                                >
                                                    <option value="">-- Brak --</option>
                                                    <option value="true">Tak</option>
                                                    <option value="false">Nie</option>
                                                </Form.Select>
                                            ) : (
                                                <Form.Control
                                                    type={d.dataType === 'NUMBER' ? 'number' : 'text'}
                                                    step={d.dataType === 'NUMBER' ? 'any' : undefined}
                                                    value={cur?.raw ?? ''}
                                                    onChange={(e) => setDrafts((p) => ({ ...p, [id]: { ...p[id], raw: e.target.value } }))}
                                                />
                                            )}
                                        </Col>
                                    )
                                })}
                            </Row>
                        </>
                    )}
                </Modal.Body>

                <Modal.Footer>
                    <Button variant="outline-secondary" onClick={onClose} disabled={saving}>
                        Anuluj
                    </Button>
                    <Button type="submit" disabled={saving || loading}>
                        {saving ? 'Zapisywanie...' : 'Zapisz'}
                    </Button>
                </Modal.Footer>
            </Form>
        </Modal>
    )
}