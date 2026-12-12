import { createContext, useContext, useEffect, useMemo, useState } from "react";

const CartContext = createContext(null);

function readSavedCart() {
  try {
    return JSON.parse(localStorage.getItem("lab03-cart") || "[]");
  } catch {
    return [];
  }
}

export function useCart() {
  const context = useContext(CartContext);
  if (!context) throw new Error("useCart phải được dùng bên trong CartProvider");
  return context;
}

export function CartProvider({ children }) {
  const [items, setItems] = useState(readSavedCart);

  useEffect(() => {
    localStorage.setItem("lab03-cart", JSON.stringify(items));
  }, [items]);

  const cart = useMemo(() => {
    // Câu E: không cho số lượng trong giỏ vượt tồn kho. Trả về false nếu không thêm được.
    const add = (product, quantity) => {
      const stock = Number(product.quantity ?? 0);
      const found = items.find((item) => item.productId === product.id);
      const nextQuantity = (found ? found.quantity : 0) + quantity;
      if (nextQuantity > stock) return false;

      setItems((current) => {
        const exists = current.find((item) => item.productId === product.id);
        if (exists) {
          return current.map((item) =>
            item.productId === product.id
              ? { ...item, quantity: item.quantity + quantity, stock }
              : item,
          );
        }
        return [
          ...current,
          {
            productId: product.id,
            name: product.name,
            price: Number(product.price),
            quantity,
            stock,
          },
        ];
      });
      return true;
    };

    const setQuantity = (productId, quantity) => {
      if (quantity < 1) return;
      const found = items.find((item) => item.productId === productId);
      if (found?.stock != null && quantity > found.stock) return;
      setItems((current) =>
        current.map((item) =>
          item.productId === productId ? { ...item, quantity } : item,
        ),
      );
    };

    const remove = (productId) =>
      setItems((current) => current.filter((item) => item.productId !== productId));

    return {
      items,
      add,
      setQuantity,
      remove,
      clear: () => setItems([]),
      total: items.reduce((sum, item) => sum + item.price * item.quantity, 0),
      count: items.reduce((sum, item) => sum + item.quantity, 0),
    };
  }, [items]);

  return <CartContext.Provider value={cart}>{children}</CartContext.Provider>;
}
