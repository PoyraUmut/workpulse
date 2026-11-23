import { configureStore, createSlice } from "@reduxjs/toolkit";

import authReducer from "../../features/auth/store/authSlice";

const appSlice = createSlice({
  name: "app",
  initialState: {},
  reducers: {},
});

export const store = configureStore({
  reducer: {
    app: appSlice.reducer,
    auth: authReducer,
  },
});
