import { create } from 'zustand'
import { persist } from 'zustand/middleware'

export const useAuthStore = create(
  persist(
    (set, get) => ({
      // JWT is stored in-memory only (NOT localStorage)
      accessToken: null,
      user: null,
      isAuthenticated: false,

      setAuth: (accessToken, user) => set({
        accessToken, user, isAuthenticated: true,
      }),

      updateUser: (user) => set({ user }),

      logout: () => set({
        accessToken: null, user: null, isAuthenticated: false,
      }),

      getToken: () => get().accessToken,
    }),
    {
      name: 'jobfit-auth',
      // Only persist user profile, NOT the access token
      partialize: (state) => ({ user: state.user }),
    }
  )
)
