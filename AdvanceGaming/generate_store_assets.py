import os
import pathlib
from PIL import Image, ImageOps

# Paths
artifact_dir = pathlib.Path(r"C:/Users/USER/.gemini/antigravity/brain/a40b130e-f79e-441e-8fae-5667c65d7ac6")
uploaded_dir = artifact_dir / ".user_uploaded"
# Destination for store assets
dest_dir = pathlib.Path(r"C:/Users/USER/Downloads/All project file/AdvanceGaming_fixed/AdvanceGaming/store_assets")
dest_dir.mkdir(parents=True, exist_ok=True)

# 1. Process feature graphic
feature_src = artifact_dir / "advance_gaming_feature_graphic_1794497104535.jpg"
feature_dst = dest_dir / "feature_graphic.png"
if feature_src.exists():
    img = Image.open(feature_src)
    # Resize while keeping aspect ratio, then pad to 1024x500
    target_size = (1024, 500)
    img = ImageOps.fit(img, target_size, Image.LANCZOS, centering=(0.5, 0.5))
    img.save(feature_dst, format="PNG")
    print(f"Feature graphic saved to {feature_dst}")
else:
    print("Feature graphic source not found!")

# 2. Process screenshots (take up to 5 images)\n# Map indices to descriptive filenames\nfilename_map = {\n    1: "home_screen.png",\n    2: "settings_screen.png",\n    3: "leaderboard.png",\n    4: "match_screen.png",\n    5: "profile.png"\n}\n\n# Supported image extensions\nexts = {".png", ".jpg", ".jpeg"}\n# Gather files sorted by name\nfiles = sorted([p for p in uploaded_dir.iterdir() if p.suffix.lower() in exts])\n# Desired screenshot size (portrait)\nss_target = (1080, 1920)\nfrom PIL import ImageDraw, ImageFont\nfor idx, src_path in enumerate(files[:5], start=1):\n    img = Image.open(src_path)
    # Ensure correct orientation: rotate if width > height (landscape)
    if img.width > img.height:
        img = img.rotate(90, expand=True)\n    img = ImageOps.fit(img, ss_target, Image.LANCZOS, centering=(0.5, 0.5))\n    # Add overlay label at bottom\n    draw = ImageDraw.Draw(img)\n    overlay_height = 80\n    overlay = Image.new('RGBA', (img.width, overlay_height), (0, 0, 0, 180))\n    img.paste(overlay, (0, img.height - overlay_height), overlay)\n    # Use default font\n    try:\n        font = ImageFont.truetype("arial.ttf", 36)\n    except Exception:\n        font = ImageFont.load_default()\n    text = "Advance Gaming – Play Store Screenshot"\n    text_w, text_h = draw.textsize(text, font=font)\n    text_x = (img.width - text_w) // 2\n    text_y = img.height - overlay_height + (overlay_height - text_h) // 2\n    draw.text((text_x, text_y), text, fill=(255,255,255,255), font=font)\n    # Save with descriptive name\n    dst_name = filename_map.get(idx, f"screenshot_{idx}.png")\n    dst_path = dest_dir / dst_name\n    img.save(dst_path, format="PNG")\n    print(f"Screenshot {idx} saved to {dst_path}")
# Old generic screenshot block removed – using descriptive filenames now.

# 3. Write privacy policy markdown
privacy_md = dest_dir.parent / "docs" / "privacy_policy.md"
privacy_md.parent.mkdir(parents=True, exist_ok=True)
policy_text = r"""# Privacy Policy

**Effective date:** September 1, 2024

## 1. Introduction

Advance Gaming ("we", "our", or "us") respects your privacy and is committed to protecting your personal data. This Privacy Policy explains what information we collect, how we use it, and your rights regarding that data when you use our Android game application ("the App").

## 2. Information We Collect

- **Personal Information:** When you sign in with Google, we receive your Google Account email address, name, and profile picture.
- **Device Information:** Device model, operating system version, unique device identifiers (e.g., Android ID), and IP address.
- **Usage Data:** In‑app actions, game scores, leaderboard rankings, session duration, and crash reports.
- **Analytics & Advertising:** Firebase Analytics identifiers and, if you enable ads, advertising IDs.
- **Optional Payments Data:** If you make in‑app purchases, we collect transaction IDs and purchase details provided by Google Play.

## 3. How We Use Your Information

- Provide and maintain the App’s core functionality (e.g., authentication, leaderboard).
- Personalize your experience and display relevant content.
- Analyze usage patterns to improve the game and prevent fraud.
- Send you transactional communications related to purchases.
- Comply with legal obligations and enforce our Terms of Service.

## 4. Data Sharing and Disclosure

- **Google Play Services:** For authentication and in‑app purchases.
- **Firebase Services:** For analytics, crash reporting, and cloud messaging.
- **Third‑Party Service Providers:** Any partner that processes data on our behalf (e.g., cloud hosting). They are contractually obligated to protect your data.
- **Legal Requirements:** We may disclose information if required by law or to protect our rights.

## 5. Data Retention

We retain personal data only as long as necessary to fulfill the purposes described in this policy, or as required by law. Account‑related data is removed if you delete your Google account or request deletion through the App’s “Delete Account” option.

## 6. Your Rights

- **Access & Correction:** You may view and edit your profile information within the App.
- **Deletion:** You can delete your account data via the App settings or by revoking Google sign‑in permissions.
- **Data Export:** Request a copy of your data by contacting us at support@advancegaming.example.

## 7. Security

We implement industry‑standard security measures (encryption in transit, secure storage) to protect your data. However, no method is 100 % secure; we cannot guarantee absolute security.

## 8. Children’s Privacy

The App is not directed to children under 13. We do not knowingly collect personal data from children.

## 9. Changes to This Privacy Policy

We may update this policy from time to time. Changes will be posted within the App and the effective date will be revised.

## 10. Contact Us

If you have any questions or concerns about this Privacy Policy, please contact us at:

**Email:** support@advancegaming.example
**Address:** 123 Gaming Avenue, Tech City, Country
"""
with open(privacy_md, "w", encoding="utf-8") as f:
    f.write(policy_text)
print(f"Privacy policy written to {privacy_md}")
