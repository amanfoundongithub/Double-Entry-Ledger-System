export type AccountType = 'ASSET' | 'LIABILITY' | 'EQUITY' | 'REVENUE' | 'EXPENSE';
export type NormalSide = 'DEBIT' | 'CREDIT';
export type CashFlowCategory = 'OPERATING' | 'INVESTING' | 'FINANCING' | 'NONE';
export type EntryStatus = 'POSTED' | 'REVERSED';
export type EntryType = 'STANDARD' | 'ADJUSTING' | 'REVERSING' | 'CLOSING';
export type PeriodStatus = 'OPEN' | 'ADJUSTING' | 'CLOSED' | 'LOCKED';
export type TemplateCategory = 'REVENUE' | 'EXPENSE' | 'ASSET' | 'EQUITY' | 'ADJUSTMENT';
export type TemplateAllocationType = 'FIXED' | 'PERCENT' | 'BALANCING';
export type ScheduleFrequency = 'NONE' | 'WEEKLY' | 'MONTHLY' | 'QUARTERLY' | 'YEARLY';

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface Account {
  id: string;
  code: string;
  name: string;
  type: AccountType;
  normalSide: NormalSide;
  cashFlowCategory: CashFlowCategory;
  cashEquivalent: boolean;
  contra: boolean;
  currency: string;
  active: boolean;
  description?: string | null;
  parentId?: string | null;
  allowDirectPosting: boolean;
}

export interface CreateAccountRequest {
  code: string;
  name: string;
  type: AccountType;
  normalSide?: NormalSide;
  cashFlowCategory?: CashFlowCategory;
  cashEquivalent: boolean;
  contra: boolean;
  currency: string;
  description?: string;
  parentId?: string;
  allowDirectPosting: boolean;
  reason: string;
}

export interface JournalLine {
  lineNumber: number;
  accountId: string;
  accountCode: string;
  accountName: string;
  accountType: AccountType;
  debitAmount: number | string;
  creditAmount: number | string;
  memo?: string | null;
  cashFlowCategory?: CashFlowCategory | null;
}

export interface JournalEntry {
  id: string;
  entryNumber: string;
  reference?: string | null;
  sourceType: string;
  entryType: EntryType;
  status: EntryStatus;
  postingDate: string;
  transactionDate: string;
  description: string;
  periodId: string;
  reversalOfEntryId?: string | null;
  reversedByEntryId?: string | null;
  currency: string;
  totalAmount: number | string;
  lines: JournalLine[];
  createdAt: string;
  createdBy: string;
}

export interface PostJournalLineRequest {
  accountId?: string;
  accountCode?: string;
  debitAmount: number;
  creditAmount: number;
  memo?: string;
  cashFlowCategory?: CashFlowCategory;
}

export interface PostJournalEntryRequest {
  reference?: string;
  sourceType?: string;
  entryType?: EntryType;
  postingDate?: string;
  transactionDate?: string;
  description: string;
  periodId?: string;
  currency: string;
  lines: PostJournalLineRequest[];
}

export interface Period {
  id: string;
  periodCode: string;
  name: string;
  fiscalYear: number;
  periodNumber: number;
  startDate: string;
  endDate: string;
  status: PeriodStatus;
}

export interface CreatePeriodRequest {
  periodCode: string;
  name: string;
  fiscalYear: number;
  periodNumber: number;
  startDate: string;
  endDate: string;
}

export interface TemplateLine {
  lineNumber: number;
  accountCode: string;
  accountName?: string | null;
  accountType?: AccountType | null;
  side: NormalSide;
  cashFlowCategory: CashFlowCategory;
  defaultMemo?: string | null;
  allocationType: TemplateAllocationType;
  fixedAmount?: number | null;
  percentValue?: number | null;
  balancingLeg: boolean;
}

export interface TemplateSchedule {
  frequency: ScheduleFrequency;
  interval: number;
  startDate?: string | null;
  endDate?: string | null;
  nextRunDate?: string | null;
  autoAdvanceOnPost: boolean;
}

export interface Template {
  id: string;
  code: string;
  name: string;
  description?: string | null;
  defaultDescription: string;
  referencePrefix?: string | null;
  currency: string;
  category: TemplateCategory;
  systemPreset: boolean;
  active: boolean;
  lines: TemplateLine[];
  schedule?: TemplateSchedule | null;
}

export interface InstantiateTemplateRequest {
  baseAmount?: number;
  reference?: string;
  descriptionOverride?: string;
  periodId?: string;
  postingDate?: string;
}

export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
  correlationId?: string;
  timestamp?: string;
  code?: string;
}
