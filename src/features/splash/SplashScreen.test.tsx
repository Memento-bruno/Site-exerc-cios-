import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { SplashScreen } from './SplashScreen';

describe('SplashScreen', () => {
  it('mostra o logo Highlands e abre o app ao tocar', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    const onEnter = vi.fn();
    render(<SplashScreen onEnter={onEnter} />);

    expect(screen.getByRole('img', { name: 'Fullsterkur' })).toBeInTheDocument();
    const button = screen.getByRole('button', { name: /toque para abrir o app/i });
    expect(button).toHaveFocus();

    await userEvent.click(button);
    vi.advanceTimersByTime(400);
    expect(onEnter).toHaveBeenCalledTimes(1);
    vi.useRealTimers();
  });

  it('abre o app com Enter', async () => {
    const onEnter = vi.fn();
    render(<SplashScreen onEnter={onEnter} />);
    await userEvent.keyboard('{Enter}');
    await vi.waitFor(() => expect(onEnter).toHaveBeenCalled());
  });
});
