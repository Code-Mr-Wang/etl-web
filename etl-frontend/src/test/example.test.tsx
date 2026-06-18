import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';

// 一个简单的纯函数用于测试
function add(a: number, b: number) {
  return a + b;
}

describe('示例测试', () => {
  it('add 函数应正确相加', () => {
    expect(add(1, 2)).toBe(3);
    expect(add(-1, 1)).toBe(0);
  });

  it('vitest 和 DOM 环境正常工作', () => {
    render(<div data-testid="hello">Hello Vitest</div>);
    expect(screen.getByTestId('hello')).toHaveTextContent('Hello Vitest');
  });
});
