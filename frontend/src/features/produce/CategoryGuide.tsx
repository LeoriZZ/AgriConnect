import { useState } from 'react'
import { ArrowUpRight, RefreshCw } from 'lucide-react'
import { Dialog } from '../../components/Dialog'
import { useResource } from '../../hooks/useResource'
import { getCategories } from '../../services/api'
import type { Category } from '../../types/api'
import { categoryGuide } from '../../utils/categoryGuide'

export function CategoryGuide() {
  const { state, retry } = useResource(getCategories)
  const [selected, setSelected] = useState<Category | null>(null)
  const guide = selected && categoryGuide(selected.slug)

  return (
    <section id="produce" aria-labelledby="categories-title">
      <h2 id="categories-title">Explore by category</h2>
      {state.phase === 'loading' && <p role="status" className="feedback">Loading categories…</p>}
      {state.phase === 'error' && (
        <div role="alert" className="feedback">
          <p>We couldn’t load the produce guide.</p>
          <button className="action" onClick={retry}><RefreshCw size={17} /> Try again</button>
        </div>
      )}
      {state.phase === 'ready' && (state.data.length === 0
        ? <p className="feedback">The first produce guide is coming soon.</p>
        : <div className="category-grid">
          {state.data.map(category => {
            const detail = categoryGuide(category.slug)
            return (
              <button key={category.slug} className="category" onClick={() => setSelected(category)}
                aria-haspopup="dialog">
                {detail && <span className="tile" style={{ backgroundPosition: detail.position }} />}
                <span className="caption">{category.name}<ArrowUpRight aria-hidden /></span>
              </button>
            )
          })}
        </div>
      )}
      {selected && (
        <Dialog title={selected.name} onClose={() => setSelected(null)}>
          {guide ? <>
            <p className="mb-4 font-semibold text-forest">{guide.examples}</p>
            <p>{guide.tip}</p>
          </> : <p>Growing and buying tips are coming soon.</p>}
        </Dialog>
      )}
    </section>
  )
}
