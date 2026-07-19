function Button({ children, size = 'md', variant = 'primary', type = 'button', ...props }) {
  return (
    <button className={`button button--${variant} button--${size}`} type={type} {...props}>
      {children}
    </button>
  )
}

export default Button
