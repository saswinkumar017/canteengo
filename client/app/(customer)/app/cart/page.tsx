'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import Link from 'next/link';
import Card, { CardContent } from '@/components/ui/card';
import Button from '@/components/ui/button';
import { InlineLoader } from '@/components/ui/loader';
import { Trash2, Plus, Minus, ShoppingBag, ArrowLeft } from 'lucide-react';
import { useCartStore } from '@/store/cartStore';
import { api } from '@/lib/api';

interface CreateOrderRequest {
  canteenId: string;
  foodcourtId: string;
  items: { foodId: string; quantity: number }[];
  notes?: string;
}

interface OrderResponse {
  id: string;
  shortId?: string;
  orderStatus: string;
  paymentStatus: string;
  totalAmount: number;
}

export default function CartPage() {
  const router = useRouter();
  const { items, canteenId, foodcourtId, updateQuantity, removeItem, clearCart, getTotal, getItemCount } = useCartStore();
  const [notes, setNotes] = useState('');
  const [isLoading, setIsLoading] = useState(false);

  const total = getTotal();
  const itemCount = getItemCount();

  const handleCheckout = async () => {
    if (!canteenId || !foodcourtId) return;
    
    setIsLoading(true);
    try {
      const orderRequest: CreateOrderRequest = {
        canteenId,
        foodcourtId,
        items: items.map(item => ({ foodId: item.foodId, quantity: item.quantity })),
        notes: notes || undefined,
      };

      const { data: order } = await api.post<OrderResponse>('/orders/app', orderRequest);
      
      clearCart();
      router.push(`/app/checkout/${order.id}`);
    } catch (error) {
      console.error('Failed to create order:', error);
      alert('Failed to create order. Please try again.');
    } finally {
      setIsLoading(false);
    }
  };

  if (items.length === 0) {
    return (
      <div className="min-h-screen bg-slate-50">
        <div className="bg-white border-b border-slate-200">
          <div className="max-w-4xl mx-auto px-4 py-4">
            <Link href="/app" className="flex items-center gap-2 text-slate-600">
              <ArrowLeft className="w-4 h-4" />
              <span>Continue Shopping</span>
            </Link>
          </div>
        </div>
        
        <div className="flex flex-col items-center justify-center min-h-[60vh] px-4">
          <ShoppingBag className="w-16 h-16 text-slate-300 mb-4" />
          <h2 className="text-lg font-semibold text-slate-900 mb-2">Your cart is empty</h2>
          <p className="text-slate-500 text-center mb-6">Add items from a menu to get started</p>
          <Link href="/app">
            <Button variant="primary">Browse Menu</Button>
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-slate-50 pb-40">
      <div className="bg-white border-b border-slate-200 sticky top-0 z-10">
        <div className="max-w-4xl mx-auto px-4 py-4">
          <Link href="/app" className="flex items-center gap-2 text-slate-600 mb-2">
            <ArrowLeft className="w-4 h-4" />
            <span className="text-sm">Continue Shopping</span>
          </Link>
          <h1 className="text-xl font-bold text-slate-900">Cart ({itemCount} items)</h1>
        </div>
      </div>

      <main className="max-w-4xl mx-auto px-4 py-4 space-y-4">
        <div className="space-y-3">
          {items.map((item) => (
            <Card key={item.foodId} className="overflow-hidden">
              <CardContent className="p-3">
                <div className="flex items-center gap-3">
                  <div className="flex-1 min-w-0">
                    <h3 className="font-medium text-slate-900">{item.name}</h3>
                    <p className="text-sm text-slate-500">₹{item.price} each</p>
                  </div>
                  
                  <div className="flex items-center gap-2">
                    <button
                      onClick={() => updateQuantity(item.foodId, item.quantity - 1)}
                      className="w-8 h-8 rounded-full bg-slate-100 flex items-center justify-center text-slate-600"
                    >
                      <Minus className="w-4 h-4" />
                    </button>
                    <span className="w-8 text-center font-medium">{item.quantity}</span>
                    <button
                      onClick={() => updateQuantity(item.foodId, item.quantity + 1)}
                      className="w-8 h-8 rounded-full bg-slate-100 flex items-center justify-center text-slate-600"
                    >
                      <Plus className="w-4 h-4" />
                    </button>
                  </div>
                  
                  <div className="w-20 text-right">
                    <span className="font-bold text-slate-900">₹{(item.price * item.quantity).toFixed(0)}</span>
                  </div>
                  
                  <button
                    onClick={() => removeItem(item.foodId)}
                    className="w-8 h-8 rounded-full hover:bg-red-50 flex items-center justify-center text-slate-400 hover:text-red-500"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>

        <Card className="p-4">
          <label className="block text-sm font-medium text-slate-700 mb-2">
            Order Notes (optional)
          </label>
          <textarea
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            placeholder="Any special instructions..."
            className="w-full px-3 py-2 border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:border-transparent resize-none"
            rows={2}
          />
        </Card>
      </main>

      <div className="fixed bottom-0 left-0 right-0 bg-white border-t border-slate-200 p-4 shadow-lg">
        <div className="max-w-4xl mx-auto">
          <div className="flex items-center justify-between mb-4">
            <span className="text-slate-600">Total</span>
            <span className="text-2xl font-bold text-slate-900">₹{total.toFixed(0)}</span>
          </div>
          
          <Button
            variant="primary"
            className="w-full"
            size="lg"
            onClick={handleCheckout}
            isLoading={isLoading}
          >
            Proceed to Checkout
          </Button>
        </div>
      </div>
    </div>
  );
}