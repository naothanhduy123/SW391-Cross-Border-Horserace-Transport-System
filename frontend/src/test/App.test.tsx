import { render, screen } from '@testing-library/react';
import { App } from '../app/App';

describe('App', () => {
  it('hiển thị khung ứng dụng', () => {
    render(<App />);
    expect(screen.getAllByText('IRTMS').length).toBeGreaterThan(0);
  });
});
