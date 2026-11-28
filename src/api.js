// Base address of the Java backend.
const BASE_URL =
  `http://${window.location.hostname}:8081/api`;

// Sends requests to the Java backend.
// The backend currently reads POST parameters from the URL,
// so we must keep using query parameters rather than a JSON body.
export async function api(method, path, params = {}) {
  const query = new URLSearchParams();

  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null) {
      query.append(key, String(value));
    }
  });

  const queryString = query.toString();

  const url =
    BASE_URL +
    path +
    (queryString ? `?${queryString}` : "");

  const response = await fetch(url, {
    method: method,
    headers: {
      Accept: "application/json",
    },
  });

  const responseText = await response.text();

  let data = {};

  try {
    data = responseText ? JSON.parse(responseText) : {};
  } catch {
    throw new Error("The server returned an invalid response.");
  }

  if (!response.ok) {
    throw new Error(
      data.error || "Something went wrong with the request."
    );
  }

  return data;
}
