import { useCallback, useState } from 'react';
import { RouterProvider } from 'react-router-dom';
import { router } from './router';
import { SplashScreen } from '@/features/splash/SplashScreen';

/** Mostra a tela de início Highlands e, após o toque, o app. */
export function Root() {
  const [showSplash, setShowSplash] = useState(true);
  const enter = useCallback(() => setShowSplash(false), []);
  return showSplash ? <SplashScreen onEnter={enter} /> : <RouterProvider router={router} />;
}
