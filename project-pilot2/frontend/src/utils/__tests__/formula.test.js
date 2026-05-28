import { describe, it, expect } from 'vitest'
import { evaluateFormula } from '@/utils/formula'

describe('evaluateFormula', () => {
  it('evaluates arithmetic with variables', () => {
    expect(evaluateFormula('{a}+{b}*2', { a: 1, b: 3 })).toBe(7)
  })

  it('treats missing variables as 0', () => {
    expect(evaluateFormula('{missing}+1', {})).toBe(1)
  })

  it('supports unary minus and parentheses', () => {
    expect(evaluateFormula('-(1+2)*3', {})).toBe(-9)
  })

  it('rejects function calls / identifiers', () => {
    expect(() => evaluateFormula('alert(1)', {})).toThrow()
    expect(() => evaluateFormula('a+1', { a: 1 })).toThrow()
  })
})
