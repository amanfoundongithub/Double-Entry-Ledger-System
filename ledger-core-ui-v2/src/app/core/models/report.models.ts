export interface StatementLine {
  accountId?: string | null;
  accountCode: string;
  accountName: string;
  accountType: string;
  depthLevel: number;
  isSummary?: boolean;
  summary?: boolean;
  amount: number;
  subLines: StatementLine[];
}

export interface TrialBalanceRow {
  accountId: string;
  accountCode: string;
  accountName: string;
  accountType: string;
  openingBalance: number;
  periodDebits: number;
  periodCredits: number;
  netDebitBalance: number;
  netCreditBalance: number;
}

export interface TrialBalanceReport {
  currency: string;
  asOfDate: string;
  rows: TrialBalanceRow[];
  totalDebitBalances: number;
  totalCreditBalances: number;
  difference: number;
  balanced: boolean;
}

export interface IncomeStatementReport {
  currency: string;
  startDate: string;
  endDate: string;
  operatingRevenues: StatementLine[];
  costOfGoodsSold: StatementLine[];
  grossProfit: number;
  operatingExpenses: StatementLine[];
  operatingIncome: number;
  nonOperatingItems: StatementLine[];
  totalRevenue: number;
  totalExpenses: number;
  netIncome: number;
}

export interface BalanceSheetReport {
  currency: string;
  asOfDate: string;
  assets: StatementLine[];
  liabilities: StatementLine[];
  equity: StatementLine[];
  totalAssets: number;
  totalLiabilities: number;
  totalContributedEquity: number;
  cumulativeUnclosedNetIncome: number;
  totalEquityAndNetIncome: number;
  totalLiabilitiesAndEquity: number;
  outOfBalanceDifference: number;
  balanced: boolean;
}

export interface CashFlowLine {
  accountCode: string;
  accountName: string;
  inflowAmount: number;
  outflowAmount: number;
  netCashImpact: number;
}

export interface CashFlowReport {
  currency: string;
  startDate: string;
  endDate: string;
  operatingActivities: CashFlowLine[];
  investingActivities: CashFlowLine[];
  financingActivities: CashFlowLine[];
  netOperatingCashFlow: number;
  netInvestingCashFlow: number;
  netFinancingCashFlow: number;
  netCashChange: number;
  beginningCashBalance: number;
  endingCashBalanceCalculated: number;
  actualCashBalanceAtClose: number;
  reconciliationVariance: number;
  reconciled: boolean;
}

export interface AccountLedgerEntry {
  lineNumber: number;
  entryNumber: string;
  reference?: string | null;
  status: string;
  postingDate: string;
  periodId?: string | null;
  description?: string | null;
  memo?: string | null;
  debitAmount: number;
  creditAmount: number;
  runningBalance: number;
  runningBalanceSide: string;
}

export interface AccountLedgerReport {
  accountCode: string;
  accountName: string;
  accountType: string;
  currency: string;
  fromDate: string;
  toDate: string;
  openingBalance: number;
  openingBalanceSide: string;
  totalDebits: number;
  totalCredits: number;
  netChange: number;
  closingBalance: number;
  closingBalanceSide: string;
  totalTransactionCount: number;
  entries: AccountLedgerEntry[];
}

export type ReportResult =
  | TrialBalanceReport
  | IncomeStatementReport
  | BalanceSheetReport
  | CashFlowReport
  | AccountLedgerReport;
