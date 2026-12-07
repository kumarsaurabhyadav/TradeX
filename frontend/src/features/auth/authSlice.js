import { createSlice } from '@reduxjs/toolkit';

import { getTokenExpiration } from './authSession';

import { loadStoredSession } from './authStorage';


const emptyAuthState = {
  user: null,

  accessToken: null,

  expiresAt: null,

  isAuthenticated: false,
};


const initialState = () => {

  return (
    loadStoredSession() ??
    { ...emptyAuthState }
  );

};


const authSlice = createSlice({

  name: 'auth',

  initialState,

  reducers: {

    setCredentials: (state, action) => {

      const response = action.payload;

      state.user = {
        userId: response.userId,

        fullName: response.fullName,

        email: response.email,

        role: response.role,
      };

      state.accessToken = response.accessToken;

      state.expiresAt = getTokenExpiration(
        response.accessToken
      );

      state.isAuthenticated = true;

    },


    logout: () => ({
      ...emptyAuthState,
    }),

  },

});


export const {
  setCredentials,
  logout,
} = authSlice.actions;


export default authSlice.reducer;