'use client';

import { useEffect, useState } from 'react';
import { useParams, useRouter, useSearchParams } from 'next/navigation';
import Image from 'next/image';
import Link from 'next/link';
import Card, { CardContent } from '@/components/ui/card';
import Button from '@/components/ui/button';
import { PageLoader, InlineLoader } from '@/components/ui/loader';
import { ArrowLeft, Plus, Minus, ShoppingBag, Search } from 'lucide-react';
import { api } from '@/lib/api';
import { useCartStore, CartItem } from '@/store/cartStore';

interface Category {
  id: string;
  name: string;
}

interface Food {
  id: string;
  name: string;
  description?: string;
  price: number;
  imageUrl?: string;
  isAvailable: boolean;
  categoryId: string;
}

interface MenuResponse {
  categories: Category[];
  foods: Food[];
}

export default function MenuPage() {
  const params = useParams();
  const searchParams = useSearchParams();
  const router = useRouter();
  
  const foodcourtId = params.foodcourtId as string;
  const canteenId = searchParams.get('canteenId') || '';
  
  const [menu, setMenu] = useState<MenuResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [activeCategory, setActiveCategory] = useState<string>('');
  const [quantities, setQuantities] = useState<Record<string, number>>({});
  
  const { items: cartItems, addItem, updateQuantity, setContext } = useCartStore();

  useEffect(() => {
    const fetchMenu = async () => {
      try {
        const url = canteenId 
          ? `/public/menu/${canteenId}?foodcourtId=${foodcourtId}`
          : `/public/menu/${foodcourtId}`;
        const { data } = await api.get<MenuResponse>(url);
        setMenu(data);
        if (data.categories?.length > 0) {
          setActiveCategory(data.categories[0].id);
        }
        setContext(canteenId || foodcourtId, foodcourtId);
      } catch (error) {
        console.error('Failed to fetch menu:', error);
      } finally {
        setLoading(false);
      }
    };

    if (foodcourtId) fetchMenu();
  }, [foodcourtId, canteenId]);

  const getCartQuantity = (foodId: string): number => {
    const item = cartItems.find(i => i.foodId === foodId);
    return item?.quantity || 0;
  };

  const handleAddToCart = (food: Food) => {
    const qty = quantities[food.id] || 1;
    addItem({
      foodId: food.id,
      name: food.name,
      price: Number(food.price),
      quantity: qty,
      imageUrl: food.imageUrl,
    });
    setQuantities({ ...quantities, [food.id]: 1 });
  };

  const handleIncrement = (food: Food) => {
    const currentQty = getCartQuantity(food.id);
    if (currentQty > 0) {
      updateQuantity(food.id, currentQty + 1);
    } else {
      addItem({
        foodId: food.id,
        name: food.name,
        price: Number(food.price),
        quantity: 1,
        imageUrl: food.imageUrl,
      });
    }
  };

  const handleDecrement = (foodId: string) => {
    const currentQty = getCartQuantity(foodId);
    if (currentQty > 1) {
      updateQuantity(foodId, currentQty - 1);
    } else {
      updateQuantity(foodId, 0);
    }
  };

  const filteredFoods = menu?.foods.filter(
    f => activeCategory === '' || f.categoryId === activeCategory
  ) || [];

  if (loading) return <PageLoader />;

  return (
    <div className="min-h-screen bg-slate-50 pb-20">
      <div className="bg-white border-b border-slate-200 sticky top-0 z-10">
        <div className="max-w-4xl mx-auto px-4 py-4">
          <button
            onClick={() => router.back()}
            className="flex items-center gap-2 text-slate-600 hover:text-slate-900 mb-2"
          >
            <ArrowLeft className="w-4 h-4" />
            <span className="text-sm">Back</span>
          </button>
          <h1 className="text-xl font-bold text-slate-900">Menu</h1>
        </div>

        {menu?.categories && menu.categories.length > 1 && (
          <div className="max-w-4xl mx-auto px-4 pb-3 overflow-x-auto">
            <div className="flex gap-2 -mb-2">
              {menu.categories.map((category) => (
                <button
                  key={category.id}
                  onClick={() => setActiveCategory(category.id)}
                  className={`px-4 py-2 rounded-full text-sm font-medium whitespace-nowrap transition-colors ${
                    activeCategory === category.id
                      ? 'bg-emerald-600 text-white'
                      : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                  }`}
                >
                  {category.name}
                </button>
              ))}
            </div>
          </div>
        )}
      </div>

      <main className="max-w-4xl mx-auto px-4 py-4">
        {filteredFoods.length === 0 ? (
          <div className="text-center py-12">
            <p className="text-slate-500">No items available in this category</p>
          </div>
        ) : (
          <div className="grid gap-3">
            {filteredFoods.map((food) => {
              const cartQty = getCartQuantity(food.id);
              
              return (
                <Card 
                  key={food.id} 
                  className={`overflow-hidden ${!food.isAvailable ? 'opacity-50' : ''}`}
                >
                  <CardContent className="p-0">
                    <div className="flex gap-3 p-3">
                      <div className="w-20 h-20 rounded-lg bg-slate-100 flex-shrink-0 overflow-hidden">
                        {food.imageUrl ? (
                          <Image
                            src={food.imageUrl}
                            alt={food.name}
                            width={80}
                            height={80}
                            className="w-full h-full object-cover"
                          />
                        ) : (
                          <div className="w-full h-full flex items-center justify-center text-slate-400">
                            <ShoppingBag className="w-8 h-8" />
                          </div>
                        )}
                      </div>
                      
                      <div className="flex-1 min-w-0">
                        <div className="flex items-start justify-between gap-2">
                          <div>
                            <h3 className="font-medium text-slate-900">{food.name}</h3>
                            {food.description && (
                              <p className="text-sm text-slate-500 mt-0.5 line-clamp-1">{food.description}</p>
                            )}
                          </div>
                          <span className="text-lg font-bold text-emerald-600">₹{food.price}</span>
                        </div>
                        
                        <div className="mt-3">
                          {cartQty > 0 ? (
                            <div className="flex items-center gap-2">
                              <button
                                onClick={() => handleDecrement(food.id)}
                                className="w-8 h-8 rounded-full bg-slate-100 flex items-center justify-center text-slate-600 hover:bg-slate-200"
                              >
                                <Minus className="w-4 h-4" />
                              </button>
                              <span className="w-8 text-center font-medium">{cartQty}</span>
                              <button
                                onClick={() => handleIncrement(food)}
                                className="w-8 h-8 rounded-full bg-emerald-100 flex items-center justify-center text-emerald-600 hover:bg-emerald-200"
                              >
                                <Plus className="w-4 h-4" />
                              </button>
                              <span className="ml-auto font-bold text-emerald-600">
                                ₹{(Number(food.price) * cartQty).toFixed(0)}
                              </span>
                            </div>
                          ) : (
                            <Button
                              variant={food.isAvailable ? 'outline' : 'ghost'}
                              size="sm"
                              onClick={() => handleAddToCart(food)}
                              disabled={!food.isAvailable}
                              className="w-full"
                            >
                              {food.isAvailable ? 'Add to Cart' : 'Unavailable'}
                            </Button>
                          )}
                        </div>
                      </div>
                    </div>
                  </CardContent>
                </Card>
              );
            })}
          </div>
        )}
      </main>
    </div>
  );
}