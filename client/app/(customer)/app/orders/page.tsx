'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import Card, { CardContent } from '@/components/ui/card';
import { PageLoader } from '@/components/ui/loader';
import { Package, Clock, CheckCircle, XCircle } from 'lucide-react';
import { api } from '@/lib/api';

interface OrderItem {
  id: string;
  foodName: string;
  quantity: number;
  unitPrice: number;
  subtotal: number;
}

interface Order {
  id: string;
  shortId?: string;
  orderStatus: string;
  paymentStatus: string;
  totalAmount: number;
  createdAt: string;
  canteenName?: string;
  foodcourtName?: string;
  items: OrderItem[];
}

const statusConfig: Record<string, { label: string; color: string; icon: typeof Clock }> = {
  PENDING_PAYMENT: { label: 'Pending Payment', color: 'bg-amber-100 text-amber-700', icon: Clock },
  CONFIRMED: { label: 'Confirmed', color: 'bg-blue-100 text-blue-700', icon: Package },
  PREPARING: { label: 'Preparing', color: 'bg-purple-100 text-purple-700', icon: Clock },
  READY: { label: 'Ready', color: 'bg-emerald-100 text-emerald-700', icon: CheckCircle },
  COMPLETED: { label: 'Completed', color: 'bg-slate-100 text-slate-700', icon: CheckCircle },
  CANCELLED: { label: 'Cancelled', color: 'bg-red-100 text-red-700', icon: XCircle },
};

export default function OrdersPage() {
  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchOrders = async () => {
      try {
        const { data } = await api.get<{ content: Order[] }>('/orders/user');
        setOrders(data.content || []);
      } catch (error) {
        console.error('Failed to fetch orders:', error);
      } finally {
        setLoading(false);
      }
    };

    fetchOrders();
  }, []);

  if (loading) return <PageLoader />;

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="bg-white border-b border-slate-200">
        <div className="max-w-4xl mx-auto px-4 py-4">
          <h1 className="text-xl font-bold text-slate-900">My Orders</h1>
        </div>
      </div>

      <main className="max-w-4xl mx-auto px-4 py-4">
        {orders.length === 0 ? (
          <div className="text-center py-12">
            <Package className="w-16 h-16 text-slate-300 mx-auto mb-4" />
            <h2 className="text-lg font-semibold text-slate-900 mb-2">No orders yet</h2>
            <p className="text-slate-500 mb-6">Your order history will appear here</p>
            <Link href="/app" className="inline-block">
              <span className="text-emerald-600 font-medium">Browse Menu →</span>
            </Link>
          </div>
        ) : (
          <div className="space-y-3">
            {orders.map((order) => {
              const status = statusConfig[order.orderStatus] || { label: order.orderStatus, color: 'bg-slate-100 text-slate-700', icon: Clock };
              const StatusIcon = status.icon;
              
              return (
                <Link key={order.id} href={`/app/order/${order.id}`}>
                  <Card className="hover:border-emerald-300 transition-colors">
                    <CardContent className="p-4">
                      <div className="flex items-start justify-between mb-3">
                        <div>
                          <p className="text-sm text-slate-500">Order #{order.shortId || order.id.slice(0, 8)}</p>
                          <p className="text-xs text-slate-400">
                            {new Date(order.createdAt).toLocaleDateString('en-IN', {
                              day: 'numeric',
                              month: 'short',
                              hour: '2-digit',
                              minute: '2-digit',
                            })}
                          </p>
                        </div>
                        <span className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium ${status.color}`}>
                          <StatusIcon className="w-3.5 h-3.5" />
                          {status.label}
                        </span>
                      </div>
                      
                      <div className="flex items-center justify-between">
                        <span className="text-sm text-slate-600">
                          {order.items?.length || 0} items
                        </span>
                        <span className="font-bold text-slate-900">₹{order.totalAmount}</span>
                      </div>
                    </CardContent>
                  </Card>
                </Link>
              );
            })}
          </div>
        )}
      </main>
    </div>
  );
}