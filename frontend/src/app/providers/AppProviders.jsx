import { Provider } from 'react-redux';

import {
  QueryClientProvider,
} from '@tanstack/react-query';

import { BrowserRouter } from 'react-router-dom';

import { Toaster } from 'sonner';

import { store } from '../store/store';

import { queryClient } from './queryClient';

import AuthSessionManager from '../../features/auth/AuthSessionManager';

import WebSocketManager from './WebSocketManager';


export default function AppProviders({ children }) {

  return (

    <Provider store={store}>

      <QueryClientProvider client={queryClient}>

        <BrowserRouter>

          <AuthSessionManager />

          <WebSocketManager />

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