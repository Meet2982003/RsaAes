import React from "react";
import { useRouter } from "next/navigation";
import { removeToken } from "../lib/auth";

export default function Navbar() {
  const router = useRouter();

  function handleLogout() {
    removeToken();
    router.push("/login");
  }

  return (
    <nav className="navbar">
      <h3>SecureApp</h3>
      <button onClick={handleLogout}>Logout</button>
    </nav>
  );
}
