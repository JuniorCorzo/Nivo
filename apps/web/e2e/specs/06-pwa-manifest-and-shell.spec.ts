import { expect, test } from "@playwright/test";

test.describe("PWA manifest and shell metadata", () => {
  test("exposes valid web app manifest, icons, and mobile meta tags", async ({
    page,
    request,
  }) => {
    await page.goto("/");

    const manifestLink = page.locator('link[rel="manifest"]');
    await expect(manifestLink).toHaveAttribute("href", "manifest.webmanifest");

    const themeColor = page.locator('meta[name="theme-color"]');
    await expect(themeColor).toHaveAttribute("content", "#09090b");

    const appleTouchIcon = page.locator('link[rel="apple-touch-icon"]');
    await expect(appleTouchIcon).toHaveAttribute(
      "href",
      "icons/apple-touch-icon.png"
    );

    const manifestResponse = await request.get("/manifest.webmanifest");
    expect(manifestResponse.status()).toBe(200);

    const manifest = (await manifestResponse.json()) as {
      name: string;
      short_name: string;
      display: string;
      start_url: string;
      icons: { src: string; sizes: string; purpose?: string }[];
    };

    expect(manifest.short_name).toBe("Nivo");
    expect(manifest.display).toBe("standalone");
    expect(manifest.start_url).toBe("/app/dashboard");

    const sizes = manifest.icons.map(
      (icon) => `${icon.sizes}:${icon.purpose ?? "any"}`
    );
    expect(sizes).toContain("192x192:any");
    expect(sizes).toContain("512x512:any");
    expect(sizes).toContain("192x192:maskable");
    expect(sizes).toContain("512x512:maskable");

    const iconPaths = [
      "/icons/icon-192x192.png",
      "/icons/icon-512x512.png",
      "/icons/icon-maskable-512x512.png",
      "/icons/apple-touch-icon.png",
    ];

    const iconResponses = await Promise.all(
      iconPaths.map(async (iconPath) => ({
        iconPath,
        response: await request.get(iconPath),
      }))
    );

    for (const { iconPath, response } of iconResponses) {
      expect(response.status(), `Icon ${iconPath} should resolve 200`).toBe(
        200
      );
    }
  });
});
