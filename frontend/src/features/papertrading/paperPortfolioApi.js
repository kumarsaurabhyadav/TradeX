import { apiClient } from '../../services/api/apiClient';

const PAPER_PORTFOLIO = '/paper-portfolio';


export async function getPaperHoldings(signal) {

  const response = await apiClient.get(
    `${PAPER_PORTFOLIO}/holdings`,
    { signal }
  );

  return response.data;
}


export async function getPaperPortfolioSummary(signal) {

  const response = await apiClient.get(
    `${PAPER_PORTFOLIO}/summary`,
    { signal }
  );

  return response.data;
}