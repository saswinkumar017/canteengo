import { NextResponse } from 'next/server';
import type { NextRequest } from 'next/server';

export function middleware(request: NextRequest) {
  const { pathname } = request.nextUrl;
  
  const accessToken = request.cookies.get('accessToken')?.value;
  const userId = request.cookies.get('userId')?.value;
  const role = request.cookies.get('role')?.value;
  const isDefaultPassword = request.cookies.get('isDefaultPassword')?.value === 'true';

  const publicPaths = ['/login', '/reset-password', '/api/v1/auth'];
  const isPublicPath = publicPaths.some(path => pathname.startsWith(path));

  if (!accessToken && !isPublicPath) {
    return NextResponse.redirect(new URL('/login', request.url));
  }

  if (pathname === '/' && accessToken) {
    if (isDefaultPassword) {
      return NextResponse.redirect(new URL('/reset-password', request.url));
    }
    const roleRoutes: Record<string, string> = {
      CUSTOMER: '/app',
      FOODCOURT_ADMIN: '/foodcourt',
      CANTEEN_ADMIN: '/admin',
      DEVELOPER: '/developer',
    };
    const route = roleRoutes[role || ''];
    if (route) {
      return NextResponse.redirect(new URL(route, request.url));
    }
  }

  if (pathname === '/login' && accessToken) {
    const roleRoutes: Record<string, string> = {
      CUSTOMER: '/app',
      FOODCOURT_ADMIN: '/foodcourt',
      CANTEEN_ADMIN: '/admin',
      DEVELOPER: '/developer',
    };
    const route = roleRoutes[role || ''];
    if (route) {
      return NextResponse.redirect(new URL(route, request.url));
    }
  }

  if (isDefaultPassword && pathname !== '/reset-password') {
    return NextResponse.redirect(new URL('/reset-password', request.url));
  }

  const rolePermissions: Record<string, string[]> = {
    CUSTOMER: ['/app'],
    FOODCOURT_ADMIN: ['/foodcourt'],
    CANTEEN_ADMIN: ['/admin'],
    DEVELOPER: ['/developer'],
  };

  const allowedRoutes = rolePermissions[role || ''] || [];
  const hasAccess = allowedRoutes.some(route => pathname.startsWith(route));
  
  if (!hasAccess && !isPublicPath && accessToken) {
    const roleRoutes: Record<string, string> = {
      CUSTOMER: '/app',
      FOODCOURT_ADMIN: '/foodcourt',
      CANTEEN_ADMIN: '/admin',
      DEVELOPER: '/developer',
    };
    return NextResponse.redirect(new URL(roleRoutes[role || ''] || '/login', request.url));
  }

  return NextResponse.next();
}

export const config = {
  matcher: [
    '/((?!_next/static|_next/image|favicon.ico|public/).*)',
  ],
};