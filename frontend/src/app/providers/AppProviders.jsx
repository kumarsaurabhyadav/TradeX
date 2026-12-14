import {
  lazy,
  Suspense,
} from 'react';

import { Provider } from 'react-redux';

import {
  QueryClientProvider,
} from '@tanstack/react-query';

import { BrowserRouter } from 'react-router-dom';

import { Toaster } from 'sonner';

import { store } from '../store/store';

import { queryClient } from './queryClient';

import AuthSessionManager from '../../features/auth/AuthSessionManager';

const WebSocketManager = lazy(
  () => import('./WebSocketManager')
);


export default function AppProviders({ children }) {

  return (

    <Provider store={store}>

      <QueryClientProvider client={queryClient}>

        <BrowserRouter>

          <AuthSessionManager />

          <Suspense fallback={null}>
            <WebSocketManager />
          </Suspense>

          {children}

          <Toaster
            theme="dark"
            position="top-right"
            richColors
            closeButton
          />

        </BrowserRouter>

      </QueryClientProvider>

    </Provider>
  );
}