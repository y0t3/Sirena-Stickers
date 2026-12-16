from pathlib import Path
import hashlib
root=Path("app/src/main/assets/fonts")
expected={
    "Anton-Regular.ttf": "4d65707db9d8663ccfa99cd28cd3a4e0025be178",
    "anton-OFL.txt": "93feddee37145696e123ea65a6772cab09663f9e",
    "Bangers-Regular.ttf": "9b0f8c1f1b45e7bb4971b7d6a8604f9aacacdd32",
    "bangers-OFL.txt": "bf717d4be410cf7616b9bd345b40ab4817a26e6f",
    "ComicNeue-Bold.ttf": "378eb2004a5bdb5ff06e97fc709ec4f1fc205d80",
    "comicneue-OFL.txt": "1a1fefa43bba6bb1b5a2530d780b3fa0d122cb43",
    "LilitaOne-Regular.ttf": "fdec368cbd478e437f0476a538c3868723aed296",
    "lilitaone-OFL.txt": "055594f2f330e835940070f2d5944a2331c7c299",
    "Sigmar-Regular.ttf": "fb2cd4bf571f289936fa0a8588bfc2bb82d69f1a",
    "sigmar-OFL.txt": "e94ae42a5644a2db509ebea6dcbcc8e26e629117",
    "Knewave-Regular.ttf": "2b9ec11bf057dfc095559f945b84881b56bc8a49",
    "knewave-OFL.txt": "ce82823e7509a6b22b762840a4307b40a6d74742",
    "FreckleFace-Regular.ttf": "b5e4196fc3fb22d33f91890c87259a8430d3efca",
    "freckleface-OFL.txt": "5e7e1aaea3cf32c858ae6fb7fbf9f0536e6bfe42",
    "Creepster-Regular.ttf": "668c59cf43b545294b1fd778ee0cd0f4e18cd02c",
    "creepster-OFL.txt": "92bc9bee87bafcb1a3ccc6854ba98683411ae7e0",
    "Bungee-Regular.ttf": "59dfddc539f9ebbaf5134c7b272970d88aba0ba9",
    "bungee-OFL.txt": "6f47072f01b8698301896b247b7087c023a4da2d",
    "RussoOne-Regular.ttf": "ba837270804167268bcd395a8a063ac26a77b72c",
    "russoone-OFL.txt": "7a9a50091e7b1a84aa9253c4920a3d339cc00478",
    "BowlbyOneSC-Regular.ttf": "098072dee4bd211e7133b3a8989dd6907e2df357",
    "bowlbyonesc-OFL.txt": "256bd41f22019f3f63786f4766f01b6d906f211e",
    "PatrickHand-Regular.ttf": "fb45ccdbd344ab7f9f4ae98792521405e48cda3e",
    "patrickhand-OFL.txt": "4d5f9447f48357b6a4ac294604954b274059d119",
}
for name, sha in expected.items():
    data=(root/name).read_bytes()
    assert hashlib.sha1(b"blob "+str(len(data)).encode()+b"\0"+data).hexdigest()==sha, name
    if name.endswith(".ttf"):
        assert data[:4] in (b"\x00\x01\x00\x00",b"OTTO"),name
    else:
        assert b"SIL OPEN FONT LICENSE" in data.upper(),name
print("Verified 12 font files and 12 OFL licenses")
