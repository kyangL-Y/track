// Safe formula evaluator for SmartTable "formula" fields.
// Supports numbers, + - * / % and parentheses, and variables in `{var}` form.
// Intentionally does NOT support identifiers, function calls, property access, etc.

const MAX_FORMULA_LEN = 2000

const isWhitespace = ch => ch === ' ' || ch === '\t' || ch === '\n' || ch === '\r'
const isDigit = ch => ch >= '0' && ch <= '9'
const isIdentChar = ch =>
  (ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || isDigit(ch) || ch === '_'

const precedence = op => {
  switch (op) {
    case 'u-':
      return 3
    case '*':
    case '/':
    case '%':
      return 2
    case '+':
    case '-':
      return 1
    default:
      return 0
  }
}

const isOperator = t => t && t.type === 'op'

function tokenize(formula) {
  if (typeof formula !== 'string') formula = String(formula ?? '')
  if (formula.length > MAX_FORMULA_LEN) throw new Error('Formula too long')

  const tokens = []
  let i = 0

  while (i < formula.length) {
    const ch = formula[i]

    if (isWhitespace(ch)) {
      i += 1
      continue
    }

    if (ch === '{') {
      const start = i
      i += 1
      let name = ''
      while (i < formula.length && formula[i] !== '}') {
        const c = formula[i]
        if (!isIdentChar(c))
          throw new Error(
            `Invalid variable name near: ${formula.slice(start, Math.min(start + 20, formula.length))}`
          )
        name += c
        i += 1
      }
      if (i >= formula.length || formula[i] !== '}') throw new Error('Unclosed variable reference')
      i += 1
      if (!name) throw new Error('Empty variable reference')
      tokens.push({ type: 'var', name })
      continue
    }

    if (isDigit(ch) || ch === '.') {
      const start = i
      let hasDot = ch === '.'
      i += 1
      while (i < formula.length) {
        const c = formula[i]
        if (isDigit(c)) {
          i += 1
          continue
        }
        if (c === '.') {
          if (hasDot) break
          hasDot = true
          i += 1
          continue
        }
        break
      }
      const raw = formula.slice(start, i)
      const num = Number(raw)
      if (!Number.isFinite(num)) throw new Error(`Invalid number: ${raw}`)
      tokens.push({ type: 'num', value: num })
      continue
    }

    if (ch === '(' || ch === ')') {
      tokens.push({ type: 'paren', value: ch })
      i += 1
      continue
    }

    if (ch === '+' || ch === '-' || ch === '*' || ch === '/' || ch === '%') {
      tokens.push({ type: 'op', value: ch })
      i += 1
      continue
    }

    throw new Error(`Unsupported character: ${ch}`)
  }

  return tokens
}

function toRpn(tokens) {
  const output = []
  const ops = []
  let prev = null

  for (const t of tokens) {
    if (t.type === 'num' || t.type === 'var') {
      output.push(t)
      prev = t
      continue
    }

    if (t.type === 'paren') {
      if (t.value === '(') {
        ops.push(t)
        prev = t
        continue
      }
      // ')'
      while (
        ops.length > 0 &&
        !(ops[ops.length - 1].type === 'paren' && ops[ops.length - 1].value === '(')
      ) {
        output.push(ops.pop())
      }
      if (ops.length === 0) throw new Error('Mismatched parentheses')
      ops.pop() // pop '('
      prev = t
      continue
    }

    if (t.type === 'op') {
      let op = t.value
      // unary minus
      if (
        op === '-' &&
        (prev === null || isOperator(prev) || (prev.type === 'paren' && prev.value === '('))
      ) {
        op = 'u-'
      }
      const curr = { type: 'op', value: op }

      while (ops.length > 0) {
        const top = ops[ops.length - 1]
        if (top.type !== 'op') break
        if (precedence(top.value) >= precedence(curr.value)) output.push(ops.pop())
        else break
      }

      ops.push(curr)
      prev = curr
      continue
    }

    throw new Error('Unexpected token')
  }

  while (ops.length > 0) {
    const top = ops.pop()
    if (top.type === 'paren') throw new Error('Mismatched parentheses')
    output.push(top)
  }

  return output
}

function evalRpn(rpn, context) {
  const stack = []
  const ctx = context && typeof context === 'object' ? context : {}

  for (const t of rpn) {
    if (t.type === 'num') {
      stack.push(t.value)
      continue
    }
    if (t.type === 'var') {
      const raw = ctx[t.name]
      const num = Number(raw)
      stack.push(Number.isFinite(num) ? num : 0)
      continue
    }
    if (t.type === 'op') {
      if (t.value === 'u-') {
        if (stack.length < 1) throw new Error('Bad expression')
        const a = stack.pop()
        stack.push(-a)
        continue
      }

      if (stack.length < 2) throw new Error('Bad expression')
      const b = stack.pop()
      const a = stack.pop()

      let out
      switch (t.value) {
        case '+':
          out = a + b
          break
        case '-':
          out = a - b
          break
        case '*':
          out = a * b
          break
        case '/':
          if (b === 0) throw new Error('Division by zero')
          out = a / b
          break
        case '%':
          if (b === 0) throw new Error('Division by zero')
          out = a % b
          break
        default:
          throw new Error('Unsupported operator')
      }

      if (!Number.isFinite(out)) throw new Error('Non-finite result')
      stack.push(out)
      continue
    }

    throw new Error('Unexpected token')
  }

  if (stack.length !== 1) throw new Error('Bad expression')
  return stack[0]
}

export function evaluateFormula(formula, context) {
  const tokens = tokenize(formula ?? '')
  const rpn = toRpn(tokens)
  return evalRpn(rpn, context)
}
