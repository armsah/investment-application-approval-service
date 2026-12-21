export type Status = 'PENDING' | 'APPROVED' | 'REJECTED';
export type DecisionType = 'APPROVE' | 'REJECT';
export interface Reference { id: number; name: string; }
export interface User { username: string; roles: string[]; }
export interface Csrf { headerName: string; token: string; }
export interface Decision {
  id: number; approver: string; decision: DecisionType;
  comment: string | null; createdAt: string;
}
export interface Application {
  id: number; title: string; description: string; amount: number; currency: string;
  requester: string; category: Reference; costCenter: Reference;
  requiredApprovers: number; approvalCount: number; status: Status;
  createdAt: string; decisions: Decision[];
}
export interface ApplicationPage {
  content: Application[]; page: number; size: number; totalElements: number; totalPages: number;
}
export interface CreateApplication {
  title: string; description: string; amount: number | null;
  currency: string; categoryId: number | null; costCenterId: number | null;
}
