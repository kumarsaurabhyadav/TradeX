import axios from 'axios';

export function getApiErrorMessage(error) {
  if (axios.isAxiosError(error)) {
    if (error.response?.data?.message) {
      return error.response.data.message;
    }


    if (
      error.code === 'ECONNABORTED' ||
      error.code === 'ETIMEDOUT'
    ) {
      return 'Request timed out. Please try again.';
    }


    if (!error.response) {
      return 'Unable to connect to TradeX server.';
    }

    return `Request failed (${error.response.status})`;
  }

  if (error instanceof Error) {
    return error.message;
  }

  return 'Something went wrong.';
}


export function getApiErrorOutcome(error) {

  const outcome =
    error?.response?.data?.details?.outcome;

  if (
    outcome === 'CONFIRMED' ||
    outcome === 'UNCERTAIN'
  ) {
    return outcome;
  }

  return null;

}