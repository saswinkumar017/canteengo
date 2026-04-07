'use client';

import { useEffect, useState } from 'react';
import { useParams, useRouter } from 'next/navigation';
import Link from 'next/link';
import Card, { CardContent } from '@/components/ui/card';
import { PageLoader } from '@/components/ui/loader';
import { ArrowLeft, UtensilsCrossed } from 'lucide-react';
import { api } from '@/lib/api';

interface Foodcourt {
  id: string;
  name: string;
  description?: string;
  isActive: boolean;
}

interface Canteen {
  id: string;
  name: string;
}

export default function FoodcourtsPage() {
  const params = useParams();
  const router = useRouter();
  const canteenId = params.canteenId as string;
  
  const [foodcourts, setFoodcourts] = useState<Foodcourt[]>([]);
  const [canteen, setCanteen] = useState<Canteen | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchData = async () => {
      try {
        const [foodcourtsRes, canteenRes] = await Promise.all([
          api.get<{ content: Foodcourt[] }>(`/public/foodcourts`, { canteenId }),
          api.get<{ content: Canteen[] }>(`/public/canteens`, { id: canteenId }),
        ]);
        
        setFoodcourts(foodcourtsRes.data.content || []);
        const canteenData = canteenRes.data.content;
        if (canteenData && !Array.isArray(canteenData)) {
          setCanteen(canteenData);
        } else if (Array.isArray(canteenData) && canteenData.length > 0) {
          setCanteen(canteenData[0]);
        }
      } catch (error) {
        console.error('Failed to fetch foodcourts:', error);
      } finally {
        setLoading(false);
      }
    };

    if (canteenId) fetchData();
  }, [canteenId]);

  if (loading) return <PageLoader />;

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="bg-white border-b border-slate-200 sticky top-0 z-10">
        <div className="max-w-4xl mx-auto px-4 py-4">
          <button
            onClick={() => router.back()}
            className="flex items-center gap-2 text-slate-600 hover:text-slate-900 mb-2"
          >
            <ArrowLeft className="w-4 h-4" />
            <span className="text-sm">Back</span>
          </button>
          {canteen && (
            <h1 className="text-xl font-bold text-slate-900">{canteen.name}</h1>
          )}
        </div>
      </div>

      <main className="max-w-4xl mx-auto px-4 py-6">
        <div className="grid gap-3">
          {foodcourts.map((foodcourt) => (
            <Link 
              key={foodcourt.id} 
              href={`/app/menu/${foodcourt.id}?canteenId=${canteenId}`}
            >
              <Card className={`hover:border-emerald-300 transition-colors ${!foodcourt.isActive ? 'opacity-50' : ''}`}>
                <CardContent className="p-4">
                  <div className="flex items-center gap-4">
                    <div className="w-12 h-12 rounded-xl bg-emerald-100 flex items-center justify-center">
                      <UtensilsCrossed className="w-6 h-6 text-emerald-600" />
                    </div>
                    <div className="flex-1">
                      <h3 className="font-medium text-slate-900">{foodcourt.name}</h3>
                      {foodcourt.description && (
                        <p className="text-sm text-slate-500 mt-1">{foodcourt.description}</p>
                      )}
                    </div>
                    {!foodcourt.isActive && (
                      <span className="text-xs text-red-500 bg-red-50 px-2 py-1 rounded">Closed</span>
                    )}
                  </div>
                </CardContent>
              </Card>
            </Link>
          ))}
          
          {foodcourts.length === 0 && (
            <div className="text-center py-8">
              <p className="text-slate-500">No foodcourts available in this canteen</p>
            </div>
          )}
        </div>
      </main>
    </div>
  );
}