import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig(({ mode }) => ({
  plugins: [react()],
  // Chế độ này được bật khi chạy npm run build:readable.
  build: mode === "readable" ? {
    // Giữ xuống dòng và thụt lề trong JavaScript và CSS.
    minify: false,
    cssMinify: false,
    // Tạo bản đồ nguồn để xem mã React gốc trong DevTools.
    sourcemap: true,
    rolldownOptions: {
      output: {
        // Dùng tên tệp ngắn gọn, không thêm mã băm vào cuối tên.
        entryFileNames: "assets/[name].js",
        chunkFileNames: "assets/[name].js",
        assetFileNames: "assets/[name][extname]",
      },
    },
  } : {},
}));
