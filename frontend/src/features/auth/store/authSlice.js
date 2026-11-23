import { createSlice } from "@reduxjs/toolkit";

import { readSession } from "../authSession";

const initialSession = readSession();

const authSlice = createSlice({
  name: "auth",
  initialState: {
    session: initialSession,
    isAuthenticated: Boolean(initialSession?.accessToken),
  },
  reducers: {
    sessionStarted(state, action) {
      state.session = action.payload;
      state.isAuthenticated = true;
    },
    sessionEnded(state) {
      state.session = null;
      state.isAuthenticated = false;
    },
  },
});

export const { sessionStarted, sessionEnded } = authSlice.actions;

export default authSlice.reducer;
