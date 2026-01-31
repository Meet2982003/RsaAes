"use client";
import { useState } from "react";
import { postEncrypted } from "@/api/apiClient";

export default function OTPForm({
  email,
  onSuccess,
}: {
  email: string;
  onSuccess: (jwt: string) => void;
}) {
  const [otp, setOtp] = useState("");

  const handleSubmit = async (e: any) => {
    e.preventDefault();
    const res = await postEncrypted("/api/auth/verify-otp", { email, otp });
    console.log("email and otp", res);

    onSuccess(res);
  };

  return (
    <form onSubmit={handleSubmit}>
      <input
        placeholder="Enter OTP"
        className="border p-2 w-full"
        value={otp}
        onChange={(e) => setOtp(e.target.value)}
      />
      <button
        type="submit"
        className="mt-3 bg-green-500 text-white p-2 rounded w-full"
      >
        Verify OTP
      </button>
    </form>
  );
}
