export function getApiError(error) {
  const responseData = error.response?.data;

  return {
    message: responseData?.message ?? "Something went wrong. Please try again.",
    fieldErrors: responseData?.errors ?? {},
  };
}
