import { ChevronDown, ChevronRight, Folder, FolderOpen } from 'lucide-react'
import { useState } from 'react'
import { Button, Spinner } from 'react-bootstrap'
import type { CategoryTreeNode } from '../api/types.ts'

interface CategoryTreeProps {
    nodes: CategoryTreeNode[]
    selectedCategoryId?: number
    onSelect: (categoryId: number | undefined) => void
    isLoading: boolean
}

interface TreeNodeItemProps {
    node: CategoryTreeNode
    selectedCategoryId?: number
    onSelect: (categoryId: number | undefined) => void
    depth: number
}

function TreeNodeItem({ node, selectedCategoryId, onSelect, depth }: TreeNodeItemProps) {
    const [expanded, setExpanded] = useState(depth < 1)
    const hasChildren = Boolean(node.children && node.children.length > 0)
    const isSelected = node.id !== undefined && node.id === selectedCategoryId

    return (
        <div>
            <div
                className={`d-flex align-items-center rounded px-1 py-1 ${
                    isSelected ? 'bg-primary-subtle fw-semibold text-primary' : ''
                }`}
                style={{ paddingLeft: `${depth * 14 + 4}px` }}
            >
                <Button
                    variant="link"
                    size="sm"
                    className="p-0 me-1 text-secondary text-decoration-none"
                    style={{ width: 18 }}
                    onClick={() => setExpanded((prev) => !prev)}
                    disabled={!hasChildren}
                >
                    {hasChildren ? expanded ? <ChevronDown size={14} /> : <ChevronRight size={14} /> : null}
                </Button>

                <Button
                    variant="link"
                    size="sm"
                    className={`p-0 text-start text-decoration-none d-flex align-items-center gap-1 flex-grow-1 ${
                        isSelected ? 'text-primary fw-semibold' : 'text-dark'
                    }`}
                    onClick={() => onSelect(isSelected ? undefined : node.id)}
                >
                    {hasChildren && expanded ? <FolderOpen size={14} /> : <Folder size={14} />}
                    <span className="text-truncate">{node.name ?? '(bez nazwy)'}</span>
                </Button>
            </div>

            {hasChildren && expanded && (
                <div>
                    {node.children!.map((child) => (
                        <TreeNodeItem
                            key={child.id ?? child.path}
                            node={child}
                            selectedCategoryId={selectedCategoryId}
                            onSelect={onSelect}
                            depth={depth + 1}
                        />
                    ))}
                </div>
            )}
        </div>
    )
}

export function CategoryTree({
                                 nodes,
                                 selectedCategoryId,
                                 onSelect,
                                 isLoading,
                             }: CategoryTreeProps) {
    return (
        <div className="border rounded bg-white p-3">
            <div className="fw-semibold text-uppercase small text-secondary mb-2">Kategorie</div>

            <Button
                variant={selectedCategoryId === undefined ? 'primary' : 'light'}
                size="sm"
                className="w-100 text-start mb-2"
                onClick={() => onSelect(undefined)}
            >
                Wszystkie kategorie
            </Button>

            {isLoading ? (
                <div className="text-center py-3">
                    <Spinner animation="border" size="sm" />
                </div>
            ) : nodes.length === 0 ? (
                <div className="text-muted small">Brak kategorii w bazie.</div>
            ) : (
                <div>
                    {nodes.map((node) => (
                        <TreeNodeItem
                            key={node.id ?? node.path}
                            node={node}
                            selectedCategoryId={selectedCategoryId}
                            onSelect={onSelect}
                            depth={0}
                        />
                    ))}
                </div>
            )}
        </div>
    )
}