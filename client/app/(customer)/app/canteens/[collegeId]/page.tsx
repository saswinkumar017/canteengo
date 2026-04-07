'use client';

import { useEffect, useState } from 'react';
import { useParams, useRouter } from 'next/navigation';
import Link from 'next/link';
import Card, { CardContent } from '@/components/ui/card';
import { PageLoader } from '@/components/ui/loader';
import { ArrowLeft, MapPin } from 'lucide-react';
import { api } from '@/lib/api';

interface Canteen {
  id: string;
  name: string;
  description?: string;
  isActive: boolean;
}

interface College {
  id: string;
  name: string;
  code: string;
}

export default function CanteensPage() {
  const params = useParams();
  const router = useRouter();
  const collegeId = params.collegeId as string;
  
  const [canteens, setCanteens] = useState<Canteen[]>([]);
  const [college, setCollege] = useState<College | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchData = async () => {
      try {
        const [canteensRes, collegeRes] = await Promise.all([
          api.get<{ content: Canteen[] }>(`/public/canteens`, { collegeId }),
          api.get<{ content: College[] }>(`/public/colleges`),
        ]);
        
        setCanteens(canteensRes.data.content || []);
        const foundCollege = collegeRes.data.content?.find((c: College) => c.id === collegeId);
        if (foundCollege) setCollege(foundCollege);
      } catch (error) {
        console.error('Failed to fetch canteens:', error);
      } finally {
        setLoading(false);
      }
    };

    if (collegeId) fetchData();
  }, [collegeId]);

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
          {college && (
            <h1 className="text-xl font-bold text-slate-900">{college.name}</h1>
          )}
        </div>
      </div>

      <main className="max-w-4xl mx-auto px-4 py-6">
        <div className="grid gap-3">
          {canteens.map((canteen) => (
            <Link key={canteen.id} href={`/app/foodcourts/${canteen.id}`}>
              <Card className={`hover:border-emerald-300 transition-colors ${!canteen.isActive ? 'opacity-50' : ''}`}>
                <CardContent className="p-4">
                  <div className="flex items-center justify-between">
                    <div className="flex-1">
                      <h3 className="font-medium text-slate-900">{canteen.name}</h3>
                      {canteen.description && (
                        <p className="text-sm text-slate-500 mt-1 line-clamp-1">{canteen.description}</p>
                      )}
                    </div>
                    {!canteen.isActive && (
                      <span className="text-xs text-red-500 bg-red-50 px-2 py-1 rounded">Closed</span>
                    )}
                  </div>
                </CardContent>
              </Card>
            </Link>
          ))}
          
          {canteens.length === 0 && (
            <div className="text-center py-8">
              <p className="text-slate-500">No canteens available in this college</p>
            </div>
          )}
        </div>
      </main>
    </div>
  );
}