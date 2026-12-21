package br.edu.infnet.pethotel.aplicacao;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.Locale;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import br.edu.infnet.pethotel.aplicacao.excecao.ImagemAnuncioInvalidaException;

/**
 * Valida o conteúdo real da imagem e a recodifica antes da persistência. A
 * normalização limita dimensões e tamanho, remove metadados do arquivo original
 * e evita confiar apenas no nome ou no tipo informado pelo navegador.
 */
@Component
public class ImagemAnuncioProcessor {

	static final int TAMANHO_MAXIMO_ENTRADA = 1024 * 1024;
	private static final int MAIOR_LADO_MAXIMO = 1_920;
	private static final long PIXELS_MAXIMOS = 12_000_000L;

	public ImagemProcessada processar(MultipartFile arquivo) {
		if (arquivo == null || arquivo.isEmpty()) {
			throw new ImagemAnuncioInvalidaException("Selecione uma fotografia para o anúncio.");
		}
		if (arquivo.getSize() > TAMANHO_MAXIMO_ENTRADA) {
			throw new ImagemAnuncioInvalidaException("A fotografia deve possuir no máximo 1 MB.");
		}

		try (InputStream entrada = arquivo.getInputStream();
				ImageInputStream imagemEntrada = ImageIO.createImageInputStream(entrada)) {
			if (imagemEntrada == null) {
				throw formatoInvalido();
			}
			Iterator<ImageReader> leitores = ImageIO.getImageReaders(imagemEntrada);
			if (!leitores.hasNext()) {
				throw formatoInvalido();
			}

			ImageReader leitor = leitores.next();
			try {
				leitor.setInput(imagemEntrada, true, true);
				String formato = normalizarFormato(leitor.getFormatName());
				int largura = leitor.getWidth(0);
				int altura = leitor.getHeight(0);
				validarDimensoes(largura, altura);

				BufferedImage imagem = leitor.read(0);
				if (imagem == null) {
					throw formatoInvalido();
				}
				BufferedImage normalizada = redimensionarEConverter(imagem, formato, largura, altura);
				byte[] dados = codificar(normalizada, formato);
				if (dados.length == 0 || dados.length > TAMANHO_MAXIMO_ENTRADA) {
					throw new ImagemAnuncioInvalidaException(
							"Não foi possível reduzir a fotografia ao limite de 1 MB.");
				}
				String tipoConteudo = formato.equals("jpeg") ? "image/jpeg" : "image/png";
				String nome = normalizarNome(arquivo.getOriginalFilename(), formato);
				return new ImagemProcessada(dados, tipoConteudo, nome);
			} finally {
				leitor.dispose();
			}
		} catch (ImagemAnuncioInvalidaException exception) {
			throw exception;
		} catch (IOException | RuntimeException exception) {
			throw new ImagemAnuncioInvalidaException(
					"A fotografia está corrompida ou não pôde ser processada.");
		}
	}

	private String normalizarFormato(String formatoOriginal) {
		String formato = formatoOriginal.toLowerCase(Locale.ROOT);
		if (formato.equals("jpg") || formato.equals("jpeg")) return "jpeg";
		if (formato.equals("png")) return "png";
		throw formatoInvalido();
	}

	private void validarDimensoes(int largura, int altura) {
		if (largura <= 0 || altura <= 0 || (long) largura * altura > PIXELS_MAXIMOS) {
			throw new ImagemAnuncioInvalidaException(
					"A fotografia deve possuir dimensões válidas e no máximo 12 megapixels.");
		}
	}

	private BufferedImage redimensionarEConverter(
			BufferedImage original,
			String formato,
			int largura,
			int altura) {
		double escala = Math.min(1d, (double) MAIOR_LADO_MAXIMO / Math.max(largura, altura));
		int novaLargura = Math.max(1, (int) Math.round(largura * escala));
		int novaAltura = Math.max(1, (int) Math.round(altura * escala));
		int tipo = formato.equals("jpeg")
				? BufferedImage.TYPE_INT_RGB
				: BufferedImage.TYPE_INT_ARGB;
		BufferedImage destino = new BufferedImage(novaLargura, novaAltura, tipo);
		Graphics2D graficos = destino.createGraphics();
		try {
			if (formato.equals("jpeg")) {
				graficos.setColor(Color.WHITE);
				graficos.fillRect(0, 0, novaLargura, novaAltura);
			}
			graficos.setRenderingHint(
					RenderingHints.KEY_INTERPOLATION,
					RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			graficos.setRenderingHint(
					RenderingHints.KEY_RENDERING,
					RenderingHints.VALUE_RENDER_QUALITY);
			graficos.drawImage(original, 0, 0, novaLargura, novaAltura, null);
		} finally {
			graficos.dispose();
		}
		return destino;
	}

	private byte[] codificar(BufferedImage imagem, String formato) throws IOException {
		ByteArrayOutputStream saida = new ByteArrayOutputStream();
		if (formato.equals("png")) {
			if (!ImageIO.write(imagem, "png", saida)) throw formatoInvalido();
			return saida.toByteArray();
		}

		ImageWriter escritor = ImageIO.getImageWritersByFormatName("jpeg").next();
		try (ImageOutputStream imagemSaida = ImageIO.createImageOutputStream(saida)) {
			escritor.setOutput(imagemSaida);
			ImageWriteParam parametros = escritor.getDefaultWriteParam();
			parametros.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
			parametros.setCompressionQuality(0.86f);
			escritor.write(null, new IIOImage(imagem, null, null), parametros);
		} finally {
			escritor.dispose();
		}
		return saida.toByteArray();
	}

	private String normalizarNome(String original, String formato) {
		String nome = original == null ? "foto" : original.replace('\\', '/');
		nome = nome.substring(nome.lastIndexOf('/') + 1);
		int ultimoPonto = nome.lastIndexOf('.');
		if (ultimoPonto > 0) nome = nome.substring(0, ultimoPonto);
		nome = nome.replaceAll("[^\\p{L}\\p{N} _.-]", "_").trim();
		if (nome.isBlank()) nome = "foto";
		if (nome.length() > 220) nome = nome.substring(0, 220);
		return nome + (formato.equals("jpeg") ? ".jpg" : ".png");
	}

	private ImagemAnuncioInvalidaException formatoInvalido() {
		return new ImagemAnuncioInvalidaException(
				"Envie uma fotografia JPEG ou PNG válida.");
	}

	public record ImagemProcessada(byte[] dados, String tipoConteudo, String nomeOriginal) {

		public ImagemProcessada {
			dados = dados.clone();
		}

		@Override
		public byte[] dados() {
			return dados.clone();
		}
	}
}
