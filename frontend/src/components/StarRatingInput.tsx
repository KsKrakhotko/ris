import { useState } from 'react'

type Props = {
  value: number
  onChange: (stars: number) => void
  idPrefix?: string
}

/** Как в tickets/reviews.jsp: клик по звезде, подсветка при наведении. */
export function StarRatingInput({ value, onChange, idPrefix = 'rating' }: Props) {
  const [hover, setHover] = useState(0)
  const shown = hover || value

  return (
    <div
      className="ticket-rating-stars flex gap-2"
      role="group"
      aria-label="Оценка по пятибалльной шкале"
      onMouseLeave={() => setHover(0)}
    >
      {[1, 2, 3, 4, 5].map((n) => {
        const active = n <= shown
        return (
          <button
            key={n}
            type="button"
            id={`${idPrefix}-star-${n}`}
            className={`ticket-rating-star ${active ? 'ticket-rating-star--active' : ''}`}
            aria-pressed={value >= n}
            aria-label={`${n} из 5`}
            onMouseEnter={() => setHover(n)}
            onFocus={() => setHover(n)}
            onBlur={() => setHover(0)}
            onClick={() => onChange(n)}
          >
            <i className={active ? 'fa-solid fa-star' : 'fa-regular fa-star'} aria-hidden />
          </button>
        )
      })}
    </div>
  )
}
