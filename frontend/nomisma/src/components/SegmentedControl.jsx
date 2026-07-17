function SegmentedControl({ label, options, value, onChange }) {
  return (
    <div className="control-group" aria-label={label}>
      <span className="control-group__label">{label}</span>
      <div className="segmented-control">
        {options.map((option) => (
          <button
            aria-pressed={option.value === value}
            className="segmented-control__button"
            key={option.value}
            onClick={() => onChange(option.value)}
            type="button"
          >
            {option.label}
          </button>
        ))}
      </div>
    </div>
  )
}

export default SegmentedControl
