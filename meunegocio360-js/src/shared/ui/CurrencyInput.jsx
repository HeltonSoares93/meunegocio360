import { Form, InputGroup } from 'react-bootstrap'
import { formatBrlInput } from '../lib/currencyFormatting.js'

export function CurrencyInput({
  id,
  value,
  onChange,
  onBlur,
  invalid = false,
  describedBy,
  inputRef,
  disabled = false,
  maxLength = 20,
  ...rest
}) {
  return (
    <InputGroup hasValidation>
      <InputGroup.Text>R$</InputGroup.Text>
      <Form.Control
        {...rest}
        ref={inputRef}
        id={id}
        type="text"
        inputMode="decimal"
        autoComplete="off"
        maxLength={maxLength}
        disabled={disabled}
        value={value || ''}
        onChange={(event) => onChange(formatBrlInput(event.target.value))}
        onBlur={(event) => {
          onChange(formatBrlInput(value, true))
          onBlur?.(event)
        }}
        isInvalid={invalid}
        aria-invalid={invalid}
        aria-describedby={describedBy}
      />
    </InputGroup>
  )
}
