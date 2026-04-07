import axios from 'axios';

const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080/api/v1';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  userId: number;
  role: 'DEVELOPER' | 'CANTEEN_ADMIN' | 'FOODCOURT_ADMIN' | 'CUSTOMER';
  accessToken: string;
  refreshToken: string;
  canteenId: number | null;
  foodcourtId: number | null;
  isDefaultPassword: boolean;
  name?: string;
  email?: string;
}

export interface RegisterRequest {
  name: string;
  email: string;
  phone?: string;
  password: string;
  role?: string;
  collegeId?: number;
  canteenId?: number;
  foodcourtId?: number;
}

export interface RegisterResponse {
  message: string;
  userId?: number;
}

export interface ResetPasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export interface ApiError {
  response?: {
    data?: {
      message?: string;
      error?: string;
    };
  };
  message?: string;
}

export function getApiErrorMessage(error: ApiError): string {
  return error.response?.data?.message || error.message || 'An unexpected error occurred';
}

export async function login(credentials: LoginRequest): Promise<LoginResponse> {
  const { data } = await axios.post<LoginResponse>(`${API_BASE_URL}/auth/login`, credentials);
  return data;
}

export async function register(userData: RegisterRequest): Promise<RegisterResponse> {
  const { data } = await axios.post<RegisterResponse>(`${API_BASE_URL}/auth/register`, userData);
  return data;
}

export async function resetPassword(data: ResetPasswordRequest): Promise<{ message: string }> {
  const { data: response } = await axios.post<{ message: string }>(`${API_BASE_URL}/auth/reset-password`, data);
  return response;
}

export async function refreshToken(refreshToken: string): Promise<{ accessToken: string; refreshToken: string }> {
  const { data } = await axios.post(`${API_BASE_URL}/auth/refresh`, { refreshToken });
  return data;
}