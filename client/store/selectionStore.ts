import { create } from 'zustand';
import { persist } from 'zustand/middleware';

interface SelectionState {
  collegeId: string | null;
  collegeName: string | null;
  canteenId: string | null;
  canteenName: string | null;
  foodcourtId: string | null;
  foodcourtName: string | null;
  
  setCollege: (id: string, name: string) => void;
  setCanteen: (id: string, name: string) => void;
  setFoodcourt: (id: string, name: string) => void;
  clearSelections: () => void;
}

export const useSelectionStore = create<SelectionState>()(
  persist(
    (set) => ({
      collegeId: null,
      collegeName: null,
      canteenId: null,
      canteenName: null,
      foodcourtId: null,
      foodcourtName: null,

      setCollege: (id: string, name: string) => {
        set({ 
          collegeId: id, 
          collegeName: name,
          canteenId: null,
          canteenName: null,
          foodcourtId: null,
          foodcourtName: null,
        });
      },

      setCanteen: (id: string, name: string) => {
        set({ 
          canteenId: id, 
          canteenName: name,
          foodcourtId: null,
          foodcourtName: null,
        });
      },

      setFoodcourt: (id: string, name: string) => {
        set({ foodcourtId: id, foodcourtName: name });
      },

      clearSelections: () => {
        set({
          collegeId: null,
          collegeName: null,
          canteenId: null,
          canteenName: null,
          foodcourtId: null,
          foodcourtName: null,
        });
      },
    }),
    {
      name: 'selection-storage',
    }
  )
);