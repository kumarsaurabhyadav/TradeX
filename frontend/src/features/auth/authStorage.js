import {
  getTokenExpiration,
  isTokenExpired,
} from './authSession';

import { ROLES } from '../../constants/roles';


const AUTH_STORAGE_KEY = 'tradex.auth.session';


export function clearStoredSession() {

  try {

    localStorage.removeItem(AUTH_STORAGE_KEY);

  } catch {

    console.warn(
      '[TradeX] Unable to clear stored session'
    );

  }

}


export function saveStoredSession(auth) {

  if (
    !auth?.isAuthenticated ||
    !auth?.accessToken ||
    !auth?.user ||
    isTokenExpired(auth.accessToken)
  ) {

    clearStoredSession();

    return;
  }


  try {

    const session = {
      user: auth.user,
      accessToken: auth.accessToken,
    };

    localStorage.setItem(
      AUTH_STORAGE_KEY,
      JSON.stringify(session)
    );

  } catch {

    console.warn(
      '[TradeX] Unable to persist session'
    );

  }

}


export function loadStoredSession() {

  try {

    const storedSession = localStorage.getItem(
      AUTH_STORAGE_KEY
    );

    if (!storedSession) {
      return null;
    }


    const session = JSON.parse(storedSession);


    if (
      !session?.accessToken ||
      !session?.user?.userId ||
      !session?.user?.email ||
      !Object.values(ROLES).includes(
        session.user.role
      ) ||
      isTokenExpired(session.accessToken)
    ) {

      clearStoredSession();

      return null;
    }


    return {
      user: session.user,

      accessToken: session.accessToken,

      expiresAt: getTokenExpiration(
        session.accessToken
      ),

      isAuthenticated: true,
    };

  } catch {

    clearStoredSession();

    return null;
  }

}