'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import Card, { CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { PageLoader } from '@/components/ui/loader';
import { api } from '@/lib/api';
import { useAuthStore } from '@/store/authStore';

interface College {
  id: string;
  name: string;
  code: string;
  location?: string;
}

interface Canteen {
  id: string;
  name: string;
  description?: string;
}

export default function CustomerHomePage() {
  const { userId } = useAuthStore();
  const [colleges, setColleges] = useState<College[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchData = async () => {
      try {
        const { data } = await api.get<{ content: College[] }>('/public/colleges');
        setColleges(data.content || []);
      } catch (error) {
        console.error('Failed to fetch colleges:', error);
      } finally {
        setLoading(false);
      }
    };

    fetchData();
  }, []);

  if (loading) return <PageLoader />;

  return (
    <div className="min-h-screen bg-slate-50">
      <header className="bg-white border-b border-slate-200 sticky top-0 z-10">
        <div className="max-w-4xl mx-auto px-4 py-4 flex justify-between items-center">
          <h1 className="text-xl font-bold text-slate-900">CanteenGo</h1>
          <Link 
            href="/app/profile" 
            className="w-8 h-8 rounded-full bg-emerald-100 text-emerald-700 flex items-center justify-center text-sm font-medium"
          >
            {userId?.toString().slice(-2)}
          </Link>
        </div>
      </header>

      <main className="max-w-4xl mx-auto px-4 py-6">
        <section className="mb-8">
          <h2 className="text-lg font-semibold text-slate-900 mb-4">Select Your College</h2>
          <div className="grid gap-3">
            {colleges.map((college) => (
              <Link key={college.id} href={`/app/canteens/${college.id}`}>
                <Card className="hover:border-emerald-300 transition-colors">
                  <CardContent className="p-4">
                    <div className="flex items-center justify-between">
                      <div>
                        <h3 className="font-medium text-slate-900">{college.name}</h3>
                        <p className="text-sm text-slate-500">{college.code}</p>
                      </div>
                      {college.location && (
                        <span className="text-sm text-slate-400">{college.location}</span>
                      )}
                    </div>
                  </CardContent>
                </Card>
              </Link>
            ))}
            
            {colleges.length === 0 && (
              <div className="text-center py-8 text-slate-500">
                No colleges available
              </div>
            )}
          </div>
        </section>
      </main>
    </div>
  );
}