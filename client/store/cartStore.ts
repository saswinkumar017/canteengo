import { create } from 'zustand';
import { persist } from 'zustand/middleware';

export interface CartItem {
  foodId: string;
  name: string;
  price: number;
  quantity: number;
  imageUrl?: string;
}

interface CartState {
  items: CartItem[];
  canteenId: string | null;
  foodcourtId: string | null;
  
  addItem: (item: CartItem) => void;
  removeItem: (foodId: string) => void;
  updateQuantity: (foodId: string, quantity: number) => void;
  clearCart: () => void;
  setContext: (canteenId: string, foodcourtId: string) => void;
  getTotal: () => number;
  getItemCount: () => number;
}

export const useCartStore = create<CartState>()(
  persist(
    (set, get) => ({
      items: [],
      canteenId: null,
      foodcourtId: null,

      addItem: (item: CartItem) => {
        const { items } = get();
        const existing = items.find((i) => i.foodId === item.foodId);
        
        if (existing) {
          set({
            items: items.map((i) =>
              i.foodId === item.foodId
                ? { ...i, quantity: i.quantity + item.quantity }
                : i
            ),
          });
        } else {
          set({ items: [...items, item] });
        }
      },

      removeItem: (foodId: string) => {
        set({ items: get().items.filter((i) => i.foodId !== foodId) });
      },

      updateQuantity: (foodId: string, quantity: number) => {
        if (quantity <= 0) {
          get().removeItem(foodId);
          return;
        }
        set({
          items: get().items.map((i) =>
            i.foodId === foodId ? { ...i, quantity } : i
          ),
        });
      },

      clearCart: () => {
        set({ items: [], canteenId: null, foodcourtId: null });
      },

      setContext: (canteenId: string, foodcourtId: string) => {
        const currentCanteenId = get().canteenId;
        const currentFoodcourtId = get().foodcourtId;
        if ((currentCanteenId && currentCanteenId !== canteenId) || 
            (currentFoodcourtId && currentFoodcourtId !== foodcourtId)) {
          get().clearCart();
        }
        set({ canteenId, foodcourtId });
      },

      getTotal: () => {
        return get().items.reduce(
          (total, item) => total + item.price * item.quantity,
          0
        );
      },

      getItemCount: () => {
        return get().items.reduce((count, item) => count + item.quantity, 0);
      },
    }),
    {
      name: 'cart-storage',
    }
  )
);