export function saveToken(token:any) {
  localStorage.setItem("jwt_token", token);
}

export function getToken() {
  return localStorage.getItem("jwt_token");
}

export function removeToken() {
  localStorage.removeItem("jwt_token");
}

export function isLoggedIn() {
  return !!getToken();
}
