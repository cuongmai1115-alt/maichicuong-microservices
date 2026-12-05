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
    const add = (product, quantity) => {
      setItems((current) => {
        const found = current.find((item) => item.productId === product.id);
        if (found) {
          return current.map((item) =>
            item.productId === product.id
              ? { ...item, quantity: item.quantity + quantity }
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
          },
        ];
      });
    };

    const setQuantity = (productId, quantity) => {
      if (quantity < 1) return;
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
